// Makes the app's course catalogue (app/src/main/assets/catalogue.tsv). Owner: Member 2.
//
// Input: timetable_data.json made by github.com/damnitjoshua/um-timetable-sdk (main.js in the
// browser on TimeEdit, then cleaner.js). Re-run both once per semester, then this:
//
//   node tools/make_catalogue.js path/to/timetable_data.json
//
// Output: one line per course and one per class session, tab-separated. Exams and lecturer details
// are left out. Read by CourseCatalog.parse in the app.
//   M <code> <name> <faculty>
//   S <type> <dayOfWeek 1-7> <start HH:mm> <end HH:mm> <room> <groups, e.g. "1,2">

const fs = require('fs');
const path = require('path');

const input = process.argv[2];
if (!input) {
  console.error('Usage: node tools/make_catalogue.js path/to/timetable_data.json');
  process.exit(1);
}
const output = path.join(__dirname, '..', 'app', 'src', 'main', 'assets', 'catalogue.tsv');

const DAYS = { Monday: 1, Tuesday: 2, Wednesday: 3, Thursday: 4, Friday: 5, Saturday: 6, Sunday: 7 };
// Order the sessions are listed in the app. Types not listed here go last.
const TYPE_ORDER = ['LEC', 'TUT', 'LAB', 'PRA', 'SEM', 'ONL', 'REPROJECT'];
const TIME = /^\d{2}:\d{2}$/;

/** No tabs or line breaks inside a field, single spaces only. */
function clean(value) {
  return String(value ?? '').replace(/\s+/g, ' ').trim();
}

function byNumber(a, b) {
  return (parseInt(a, 10) || 0) - (parseInt(b, 10) || 0);
}

const modules = JSON.parse(fs.readFileSync(input, 'utf8'));
const periods = new Set();
const lines = [];
let courseCount = 0;
let sessionCount = 0;

modules
  .filter(m => /^[A-Z0-9]{3,}$/i.test(clean(m.moduleCode)))
  .sort((a, b) => clean(a.moduleCode).localeCompare(clean(b.moduleCode)))
  .forEach(m => {
    // Same type, day, time and room = one session; its groups are merged.
    const sessions = new Map();
    for (const [type, events] of Object.entries(m.activities || {})) {
      if (type === 'EXAM') continue;
      for (const e of events || []) {
        const day = DAYS[e.dayOfWeek];
        if (!day || !TIME.test(e.startTime) || !TIME.test(e.endTime) || e.endTime <= e.startTime) continue;
        const room = clean(e.room);
        const key = [type, day, e.startTime, e.endTime, room].join('|');
        if (!sessions.has(key)) {
          sessions.set(key, { type, day, start: e.startTime, end: e.endTime, room, groups: new Set() });
        }
        (e.occurrences || []).forEach(g => sessions.get(key).groups.add(clean(g).replace(/^0+(?=\d)/, '')));
      }
    }
    if (sessions.size === 0) return;

    String(m.yearPeriod || '').split(',').map(clean).filter(Boolean).forEach(p => periods.add(p));
    lines.push(['M', clean(m.moduleCode).toUpperCase(), clean(m.moduleName), clean(m.faculty)].join('\t'));
    courseCount++;

    const rank = t => (TYPE_ORDER.indexOf(t) + 1) || TYPE_ORDER.length + 1;
    [...sessions.values()]
      .sort((a, b) => rank(a.type) - rank(b.type) || a.day - b.day
        || a.start.localeCompare(b.start) || a.room.localeCompare(b.room))
      .forEach(s => {
        const groups = [...s.groups].filter(Boolean).sort(byNumber).join(',');
        lines.push(['S', s.type, s.day, s.start, s.end, s.room, groups].join('\t'));
        sessionCount++;
      });
  });

const header = [
  '# UMotion course catalogue. Do not edit: made by tools/make_catalogue.js.',
  `# Source: um-timetable-sdk (TimeEdit). Periods: ${[...periods].sort().join(', ')}`,
];
fs.mkdirSync(path.dirname(output), { recursive: true });
fs.writeFileSync(output, header.concat(lines).join('\n') + '\n', 'utf8');
console.log(`Wrote ${courseCount} courses and ${sessionCount} sessions to ${output}`
  + ` (${Math.round(fs.statSync(output).size / 1024)} KB)`);
