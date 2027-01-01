// AI evaluation (Member 5): grades what the app saved in users/{uid}/assistantHistory
// against firebase/eval/questions.json.
//
//   1. In the app, set your profile's Residential College to KK12.
//   2. Ask every question in questions.json on the Ask screen, exactly as written.
//   3. set GOOGLE_APPLICATION_CREDENTIALS=C:\keys\umotion-key.json   (PowerShell: $env:GOOGLE_APPLICATION_CREDENTIALS="C:\keys\umotion-key.json")
//      node evaluate.js <project-id> <your-login-email>
//
// Prints accuracy (start + destination both right) by question type, AI vs fallback, and
// response times, and writes eval_results.csv next to questions.json for the report.
const { initializeApp } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore } = require('firebase-admin/firestore');
const fs = require('fs');
const path = require('path');

const [projectId, email] = process.argv.slice(2);
if (!projectId || !email) {
  console.error('Usage: node evaluate.js <firebase-project-id> <login-email>');
  process.exit(1);
}
initializeApp({ projectId });

const norm = (s) => (s || '').trim().toLowerCase().replace(/\s+/g, ' ');
const pct = (a, b) => (b ? `${Math.round((100 * a) / b)}%` : '-');
const median = (xs) => {
  if (!xs.length) return 0;
  const s = [...xs].sort((a, b) => a - b);
  return s[Math.floor((s.length - 1) / 2)];
};

(async () => {
  const user = await getAuth().getUserByEmail(email);
  const snap = await getFirestore().collection('users').doc(user.uid).collection('assistantHistory').get();
  const profile = (await getFirestore().collection('users').doc(user.uid).get()).data() || {};

  // Latest answer for each question text.
  const latest = new Map();
  snap.forEach((doc) => {
    const e = doc.data();
    const key = norm(e.question);
    const t = e.createdAt ? e.createdAt.toMillis() : 0;
    if (!latest.has(key) || latest.get(key).t < t) latest.set(key, { ...e, t });
  });

  const { items } = require(path.join(__dirname, '..', 'eval', 'questions.json'));
  const rows = [];
  for (const q of items) {
    const e = latest.get(norm(q.question));
    if (!e) {
      rows.push({ ...q, asked: false });
      continue;
    }
    // '@profile': any start the app filled in from the profile counts (normally the college).
    const fromOk = q.expectedFrom === '@profile'
      ? !!e.fromPlaceId
      : (q.expectedFrom || null) === (e.fromPlaceId || null);
    const toOk = (q.expectedTo || null) === (e.toPlaceId || null);
    rows.push({ ...q, asked: true, gotFrom: e.fromPlaceId || '', gotTo: e.toPlaceId || '',
      correct: fromOk && toOk, source: e.source || '', ms: e.responseMs || 0,
      answer: (e.answer || '').replace(/\s+/g, ' ') });
  }

  const asked = rows.filter((r) => r.asked);
  console.log(`\nUser ${email}, college in profile: ${profile.residentialCollege || '(none)'}`);
  console.log(`Asked ${asked.length}/${items.length} questions\n`);
  for (const r of rows) {
    if (!r.asked) { console.log(`  --   #${r.no} not asked yet: ${r.question}`); continue; }
    console.log(`  ${r.correct ? 'OK  ' : 'MISS'} #${r.no} [${r.source}] ${(r.ms / 1000).toFixed(1)}s  ${r.question}  →  ${r.gotFrom || '?'} → ${r.gotTo || '?'}`);
  }

  console.log('\nAccuracy by type:');
  for (const type of [...new Set(items.map((q) => q.type))]) {
    const g = asked.filter((r) => r.type === type);
    console.log(`  ${type.padEnd(9)} ${g.filter((r) => r.correct).length}/${g.length}  ${pct(g.filter((r) => r.correct).length, g.length)}`);
  }
  const ok = asked.filter((r) => r.correct).length;
  const ai = asked.filter((r) => r.source === 'AI');
  const fb = asked.filter((r) => r.source !== 'AI');
  const ms = asked.map((r) => r.ms);
  console.log(`\nOverall accuracy: ${ok}/${asked.length} (${pct(ok, asked.length)})`);
  console.log(`Answered by AI: ${ai.length}, by fallback: ${fb.length}`);
  console.log(`  AI accuracy:       ${pct(ai.filter((r) => r.correct).length, ai.length)}`);
  console.log(`  Fallback accuracy: ${pct(fb.filter((r) => r.correct).length, fb.length)}`);
  if (ms.length) {
    console.log(`Response time: average ${(ms.reduce((a, b) => a + b, 0) / ms.length / 1000).toFixed(2)}s, ` +
      `median ${(median(ms) / 1000).toFixed(2)}s, slowest ${(Math.max(...ms) / 1000).toFixed(2)}s`);
  }

  const csv = [['no', 'type', 'question', 'expectedFrom', 'expectedTo', 'gotFrom', 'gotTo', 'correct', 'source', 'responseSeconds', 'answer']]
    .concat(rows.map((r) => [r.no, r.type, r.question, r.expectedFrom || '', r.expectedTo || '',
      r.asked ? r.gotFrom : 'NOT ASKED', r.asked ? r.gotTo : '', r.asked ? (r.correct ? 'yes' : 'no') : '',
      r.source || '', r.asked ? (r.ms / 1000).toFixed(2) : '', r.answer || '']))
    .map((cols) => cols.map((c) => `"${String(c).replace(/"/g, '""')}"`).join(','))
    .join('\n');
  const out = path.join(__dirname, '..', 'eval', 'eval_results.csv');
  fs.writeFileSync(out, '\ufeff' + csv);   // BOM so Excel shows BM text correctly
  console.log(`\nSaved ${out}`);
})().catch((e) => { console.error(e.message); process.exit(1); });
