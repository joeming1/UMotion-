// Works out walking routes between every pair of places in places.json and writes routes.json.
//
//   cd firebase/seed && npm run routes                  (downloads the campus map)
//   npm run routes -- C:/somewhere/campus.json          (uses / saves the map in that file)
//
// Map data © OpenStreetMap contributors (ODbL): the app must show that credit.
// One download from the Overpass API is enough: the routes are worked out on this computer.
//
// For each pair:
//   FASTEST       the quickest walk
//   MOST_COVERED  more of it under a roof, without a long detour (left out if it is no better)
// "Covered" and stairs come from the map. Shade is cover plus the trees on the map, so it is a
// low estimate. Times are for a flat walk: hills are not counted.
const fs = require('fs');
const path = require('path');

const BBOX = '3.106,101.636,3.138,101.670';
const QUERY = `[out:json][timeout:60];(way["highway"](${BBOX});way["natural"~"wood|tree_row"](${BBOX});`
  + `way["landuse"="forest"](${BBOX});node["natural"="tree"](${BBOX}););out body;>;out skel qt;`;

const WALK_M_PER_MIN = 80;        // 4.8 km/h
const STAIRS_M_PER_MIN = 40;
const TREE_SHADE_M = 6;
const COVER_WEIGHTS = [1.5, 2, 3, 5];   // how much longer 1 m in the open "feels"
const MIN_COVER_GAIN = 5;               // percentage points
const maxDetour = (minutes) => minutes * 1.5 + 2;

const NOT_WALKABLE = new Set(['motorway', 'motorway_link', 'trunk', 'trunk_link', 'construction',
  'proposed', 'bus_stop', 'raceway', 'platform']);
const BUSY_ROADS = new Set(['primary', 'primary_link', 'secondary', 'secondary_link']);

// ---- Geometry (flat map in metres: the campus is small) ----
const LAT0 = 3.12;
const toXY = (lat, lng) => [lng * 111320 * Math.cos(LAT0 * Math.PI / 180), lat * 110574];
const dist = (a, b) => Math.hypot(a[0] - b[0], a[1] - b[1]);

function distToSegment(p, a, b) {
  const dx = b[0] - a[0], dy = b[1] - a[1];
  const len2 = dx * dx + dy * dy;
  const t = len2 === 0 ? 0 : Math.max(0, Math.min(1, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / len2));
  return dist(p, [a[0] + t * dx, a[1] + t * dy]);
}

function inPolygon(p, ring) {
  let inside = false;
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const [xi, yi] = ring[i], [xj, yj] = ring[j];
    if ((yi > p[1]) !== (yj > p[1]) && p[0] < (xj - xi) * (p[1] - yi) / (yj - yi) + xi) inside = !inside;
  }
  return inside;
}

// ---- Map → graph ----
async function loadMap(file) {
  if (file && fs.existsSync(file)) return JSON.parse(fs.readFileSync(file, 'utf8'));
  console.log('Downloading the campus map from OpenStreetMap...');
  const res = await fetch('https://overpass-api.de/api/interpreter', {
    method: 'POST',
    headers: { 'User-Agent': 'campus-route-seed/1.0' },
    body: new URLSearchParams({ data: QUERY }),
  });
  if (!res.ok) throw new Error(`Overpass API returned HTTP ${res.status}. Try again in a minute.`);
  const text = await res.text();
  if (file) fs.writeFileSync(file, text);
  return JSON.parse(text);
}

function isWalkable(t) {
  if (!t.highway || NOT_WALKABLE.has(t.highway) || t.area === 'yes') return false;
  const allowed = ['yes', 'designated', 'permissive'].includes(t.foot);
  return allowed || (t.foot !== 'no' && t.foot !== 'private' && t.access !== 'no');
}

const isCovered = (t) => ['yes', 'arcade', 'colonnade'].includes(t.covered)
  || ['building_passage', 'covered'].includes(t.tunnel)
  || (t.indoor && t.indoor !== 'no') || t.highway === 'corridor';

/** Roads we would rather not send people along. Affects the choice, not the time shown. */
function dislike(t) {
  if (t.access === 'private' && !['yes', 'designated', 'permissive'].includes(t.foot)) return 3;
  return BUSY_ROADS.has(t.highway) ? 1.5 : 1;
}

function buildGraph(map) {
  const xy = new Map(), trees = [], rows = [], woods = [], ways = [];
  for (const e of map.elements) {
    if (e.type !== 'node') continue;
    xy.set(e.id, toXY(e.lat, e.lon));
    if (e.tags && e.tags.natural === 'tree') trees.push(xy.get(e.id));
  }
  for (const e of map.elements) {
    if (e.type !== 'way' || !e.tags) continue;
    const points = e.nodes.map((n) => xy.get(n));
    if (e.tags.natural === 'tree_row') rows.push(points);
    else if (e.tags.natural === 'wood' || e.tags.landuse === 'forest') woods.push(points);
    if (isWalkable(e.tags)) ways.push(e);
  }
  const underTrees = (p) => trees.some((t) => dist(p, t) <= TREE_SHADE_M)
    || rows.some((r) => r.some((q, i) => i > 0 && distToSegment(p, r[i - 1], q) <= TREE_SHADE_M))
    || woods.some((w) => inPolygon(p, w));

  const graph = new Map();
  const link = (from, to, edge) => {
    if (!graph.has(from)) graph.set(from, []);
    graph.get(from).push({ to, ...edge });
  };
  for (const way of ways) {
    const t = way.tags;
    for (let i = 1; i < way.nodes.length; i++) {
      const a = way.nodes[i - 1], b = way.nodes[i];
      const pa = xy.get(a), pb = xy.get(b);
      const covered = !!isCovered(t), stairs = t.highway === 'steps';
      const m = dist(pa, pb);
      const edge = {
        m, covered, stairs,
        shaded: covered || underTrees([(pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2]),
        minutes: m / (stairs ? STAIRS_M_PER_MIN : WALK_M_PER_MIN),
        dislike: dislike(t), name: t['name:en'] || t.name || null, kind: t.highway,
      };
      const climb = stairs && ['up', 'down'].includes(t.incline) ? t.incline : null;
      link(a, b, { ...edge, climb });
      link(b, a, { ...edge, climb: climb && (climb === 'up' ? 'down' : 'up') });
    }
  }
  return { xy, graph: largestPart(graph) };
}

/** Paths that aren't joined to the rest of the map would leave places unreachable. */
function largestPart(graph) {
  const seen = new Set();
  let best = [];
  for (const start of graph.keys()) {
    if (seen.has(start)) continue;
    const part = [start];
    seen.add(start);
    for (let i = 0; i < part.length; i++) {
      for (const e of graph.get(part[i])) if (!seen.has(e.to)) { seen.add(e.to); part.push(e.to); }
    }
    if (part.length > best.length) best = part;
  }
  return new Map(best.map((n) => [n, graph.get(n)]));
}

// ---- Shortest paths ----
/** Dijkstra from one node to all others. Returns node → {from, edge}. */
function search(graph, start, openWeight) {
  const cost = new Map([[start, 0]]), previous = new Map(), done = new Set();
  const heap = [[0, start]];
  const swap = (i, j) => { [heap[i], heap[j]] = [heap[j], heap[i]]; };
  const push = (item) => {
    let i = heap.push(item) - 1;
    while (i > 0 && heap[(i - 1) >> 1][0] > heap[i][0]) { swap(i, (i - 1) >> 1); i = (i - 1) >> 1; }
  };
  const pop = () => {
    const top = heap[0], last = heap.pop();
    if (heap.length) {
      heap[0] = last;
      for (let i = 0; ;) {
        let c = 2 * i + 1;
        if (c >= heap.length) break;
        if (c + 1 < heap.length && heap[c + 1][0] < heap[c][0]) c++;
        if (heap[c][0] >= heap[i][0]) break;
        swap(i, c); i = c;
      }
    }
    return top;
  };
  while (heap.length) {
    const [d, node] = pop();
    if (done.has(node)) continue;
    done.add(node);
    for (const edge of graph.get(node)) {
      const next = d + edge.minutes * edge.dislike * (edge.covered ? 1 : openWeight);
      if (next < (cost.get(edge.to) ?? Infinity)) {
        cost.set(edge.to, next);
        previous.set(edge.to, { from: node, edge });
        push([next, edge.to]);
      }
    }
  }
  return previous;
}

function pathTo(previous, start, end) {
  const edges = [];
  for (let n = end; n !== start; n = previous.get(n).from) {
    edges.push({ ...previous.get(n).edge, from: previous.get(n).from });
  }
  return edges.reverse();
}

// ---- Path → route ----
/** gap = metres between each place's point on the map and the nearest path. */
function measure(edges, gap) {
  const sum = (f) => edges.reduce((s, e) => s + f(e), 0);
  const metres = sum((e) => e.m) + gap;
  const share = (f) => metres === 0 ? 0 : Math.round(100 * sum((e) => (f(e) ? e.m : 0)) / metres);
  return {
    minutes: Math.max(1, Math.ceil(sum((e) => e.minutes) + gap / WALK_M_PER_MIN)),
    distanceKm: Math.max(0.01, Math.round(metres / 10) / 100),
    coveredPercent: share((e) => e.covered),
    shadedPercent: share((e) => e.shaded),
    hasStairs: edges.some((e) => e.stairs),
  };
}

const COMPASS = ['east', 'north-east', 'north', 'north-west', 'west', 'south-west', 'south', 'south-east'];
const bearing = (a, b) => Math.atan2(b[1] - a[1], b[0] - a[0]);
const roundMetres = (m) => (m < 100 ? Math.max(5, Math.round(m / 5) * 5) : Math.round(m / 10) * 10);

function describe(e) {
  if (e.stairs) return e.covered ? 'the covered stairs' : 'the stairs';
  if (e.kind === 'corridor') return 'the building corridor';
  if (e.covered) return 'the covered walkway';
  if (e.name) return e.name;
  if (e.kind === 'service') return 'the campus road';
  if (['footway', 'path', 'pedestrian', 'cycleway', 'track'].includes(e.kind)) return 'the footpath';
  return 'the road';
}

/** Step-by-step directions. Bits shorter than 15 m (crossings, kerbs) join the step before. */
function directions(edges, xy, toName) {
  const legs = [];
  for (const e of edges) {
    const last = legs[legs.length - 1], what = describe(e);
    if (last && last.what === what && last.climb === e.climb) { last.m += e.m; last.edges.push(e); }
    else legs.push({ what, climb: e.climb, stairs: e.stairs, m: e.m, edges: [e] });
  }
  const merged = [];
  for (const leg of legs) {
    const last = merged[merged.length - 1];
    if (last && ((leg.m < 15 && !leg.stairs) || (last.what === leg.what && last.climb === leg.climb))) {
      last.m += leg.m; last.edges.push(...leg.edges);
    } else merged.push({ ...leg, edges: [...leg.edges] });
  }
  const steps = merged.map((leg, i) => {
    const first = leg.edges[0], length = `about ${roundMetres(leg.m)} m`;
    if (leg.stairs) {
      return leg.climb ? `Go ${leg.climb} ${leg.what} (${length}).` : `Take ${leg.what} (${length}).`;
    }
    if (i === 0) {
      const end = leg.edges[Math.min(leg.edges.length - 1, 2)];
      const angle = bearing(xy.get(first.from), xy.get(end.to));
      return `Head ${COMPASS[(Math.round(angle / (Math.PI / 4)) + 8) % 8]} along ${leg.what} for ${length}.`;
    }
    const before = merged[i - 1].edges[merged[i - 1].edges.length - 1];
    let turn = bearing(xy.get(first.from), xy.get(first.to)) - bearing(xy.get(before.from), xy.get(before.to));
    turn = Math.atan2(Math.sin(turn), Math.cos(turn)) * 180 / Math.PI;
    const how = Math.abs(turn) < 40 ? 'Continue along' : turn > 0 ? 'Turn left onto' : 'Turn right onto';
    return `${how} ${leg.what} for ${length}.`;
  });
  steps.push(`Arrive at ${toName}.`);
  return steps;
}

const reversed = (edges) => edges.slice().reverse().map((e) => ({
  ...e, from: e.to, to: e.from, climb: e.climb && (e.climb === 'up' ? 'down' : 'up'),
}));

function toRoute(a, b, label, option, xy) {
  return {
    id: `${a.id}-${b.id}-${label === 'FASTEST' ? 'fastest' : 'covered'}`,
    fromPlaceId: a.id,
    toPlaceId: b.id,
    label,
    ...option.stats,
    steps: directions(option.edges, xy, b.name),
    stepsBack: directions(reversed(option.edges), xy, a.name),
  };
}

async function main() {
  const places = JSON.parse(fs.readFileSync(path.join(__dirname, 'places.json'), 'utf8')).items;
  const { xy, graph } = buildGraph(await loadMap(process.argv[2]));

  for (const place of places) {
    const p = toXY(place.lat, place.lng);
    place.gap = Infinity;
    for (const node of graph.keys()) {
      const d = dist(p, xy.get(node));
      if (d < place.gap) { place.gap = d; place.node = node; }
    }
    if (place.gap > 80) console.warn(`Check ${place.id}: the nearest path is ${Math.round(place.gap)} m away`);
  }

  const routes = [];
  places.forEach((a, i) => {
    const searches = [1, ...COVER_WEIGHTS].map((w) => search(graph, a.node, w));
    for (const b of places.slice(i + 1)) {
      const options = searches.map((previous) => {
        const edges = pathTo(previous, a.node, b.node);
        return { edges, stats: measure(edges, a.gap + b.gap) };
      });
      const fastest = options[0];
      const covered = options.slice(1)
        .filter((o) => o.stats.minutes <= maxDetour(fastest.stats.minutes)
          && o.stats.coveredPercent >= fastest.stats.coveredPercent + MIN_COVER_GAIN)
        .sort((x, y) => y.stats.coveredPercent - x.stats.coveredPercent || x.stats.minutes - y.stats.minutes)[0];
      routes.push(toRoute(a, b, 'FASTEST', fastest, xy));
      if (covered) routes.push(toRoute(a, b, 'MOST_COVERED', covered, xy));
    }
  });

  const note = 'Made by make_routes.js from OpenStreetMap: do not edit by hand. '
    + 'Map data © OpenStreetMap contributors, ODbL. Each pair of places is stored once and works '
    + 'in both directions: steps go from fromPlaceId to toPlaceId, stepsBack the other way.';
  // One route per line keeps the file small and its diffs readable.
  fs.writeFileSync(path.join(__dirname, 'routes.json'),
    `{\n  "_note": ${JSON.stringify(note)},\n  "items": [\n    ${routes.map((r) => JSON.stringify(r)).join(',\n    ')}\n  ]\n}\n`);
  console.log(`${places.length} places, ${routes.length} routes written to routes.json`);
}

main().catch((err) => { console.error(err.message); process.exit(1); });
