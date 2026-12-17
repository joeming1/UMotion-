// Security Rules tests for NFR-02. Run: cd firebase/tests && npm install && npm test
// Runs against the local Firestore emulator only (no real data is touched).
import { readFileSync } from 'node:fs';
import { test, before, after, beforeEach } from 'node:test';
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc, updateDoc, deleteDoc } from 'firebase/firestore';

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-umotion',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
  // Seed data written with rules disabled.
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'users/bob/timetable/slot1'), { courseCode: 'WIA2007' });
    await setDoc(doc(db, 'places/fsktm'), { name: 'FSKTM' });
    await setDoc(doc(db, 'routes/r1'), { minutes: 10 });
    await setDoc(doc(db, 'reports/rep1'), { reporterUid: 'bob', type: 'FLOOD', routeId: 'r1' });
  });
});

const as = (uid) => env.authenticatedContext(uid).firestore();
const anon = () => env.unauthenticatedContext().firestore();

test('signed-out users cannot read anything', async () => {
  await assertFails(getDoc(doc(anon(), 'users/bob/timetable/slot1')));
  await assertFails(getDoc(doc(anon(), 'places/fsktm')));
  await assertFails(getDoc(doc(anon(), 'reports/rep1')));
});

test('a user can write and read their own data', async () => {
  await assertSucceeds(setDoc(doc(as('alice'), 'users/alice/trips/t1'), { distanceKm: 0.8 }));
  await assertSucceeds(getDoc(doc(as('alice'), 'users/alice/trips/t1')));
});

test("a user cannot read or write another user's data", async () => {
  await assertFails(getDoc(doc(as('alice'), 'users/bob/timetable/slot1')));
  await assertFails(setDoc(doc(as('alice'), 'users/bob/timetable/slot2'), { courseCode: 'X' }));
});

test('places and routes are read-only', async () => {
  await assertSucceeds(getDoc(doc(as('alice'), 'places/fsktm')));
  await assertSucceeds(getDoc(doc(as('alice'), 'routes/r1')));
  await assertFails(setDoc(doc(as('alice'), 'places/fake'), { name: 'x' }));
  await assertFails(updateDoc(doc(as('alice'), 'routes/r1'), { minutes: 1 }));
});

test('reports can only be created as yourself, with a valid type', async () => {
  await assertSucceeds(setDoc(doc(as('alice'), 'reports/rep2'), { reporterUid: 'alice', type: 'FALLEN_TREE', routeId: 'r1' }));
  await assertFails(setDoc(doc(as('alice'), 'reports/rep3'), { reporterUid: 'bob', type: 'FLOOD', routeId: 'r1' }));
  await assertFails(setDoc(doc(as('alice'), 'reports/rep4'), { reporterUid: 'alice', type: 'ALIENS', routeId: 'r1' }));
});

test('nobody can edit a report, only the reporter can delete it', async () => {
  await assertFails(updateDoc(doc(as('bob'), 'reports/rep1'), { type: 'BLOCKED' }));
  await assertFails(deleteDoc(doc(as('alice'), 'reports/rep1')));
  await assertSucceeds(deleteDoc(doc(as('bob'), 'reports/rep1')));
});

test('confirmations: one per user, only by that user, valid status', async () => {
  await assertSucceeds(setDoc(doc(as('alice'), 'reports/rep1/confirmations/alice'), { status: 'STILL_THERE' }));
  await assertFails(setDoc(doc(as('alice'), 'reports/rep1/confirmations/carol'), { status: 'CLEARED' }));
  await assertFails(setDoc(doc(as('alice'), 'reports/rep1/confirmations/alice'), { status: 'MAYBE' }));
});
