// Security Rules tests for NFR-02. Run: cd firebase/tests && npm install && npm test
// Runs against the local Firestore emulator only (no real data is touched).
import { readFileSync } from 'node:fs';
import { test, before, after, beforeEach } from 'node:test';
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc, updateDoc } from 'firebase/firestore';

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
    await setDoc(doc(db, 'catalogue/walk'), { name: 'Walk' });
    await setDoc(doc(db, 'challenges/c1'), { creatorUid: 'bob', title: 'Steps' });
    await setDoc(doc(db, 'challenges/c1/participants/alice'), { progress: 100 });
  });
});

const as = (uid) => env.authenticatedContext(uid).firestore();
const anon = () => env.unauthenticatedContext().firestore();

test('signed-out users cannot read user data', async () => {
  await assertFails(getDoc(doc(anon(), 'users/bob/timetable/slot1')));
});

test('a user can write and read their own data', async () => {
  await assertSucceeds(setDoc(doc(as('alice'), 'users/alice/activityLogs/l1'), { durationMin: 20 }));
  await assertSucceeds(getDoc(doc(as('alice'), 'users/alice/activityLogs/l1')));
});

test("a user cannot read or write another user's data", async () => {
  await assertFails(getDoc(doc(as('alice'), 'users/bob/timetable/slot1')));
  await assertFails(setDoc(doc(as('alice'), 'users/bob/timetable/slot2'), { courseCode: 'X' }));
});

test('catalogue is read-only for signed-in users', async () => {
  await assertSucceeds(getDoc(doc(as('alice'), 'catalogue/walk')));
  await assertFails(setDoc(doc(as('alice'), 'catalogue/hack'), { name: 'x' }));
  await assertFails(getDoc(doc(anon(), 'catalogue/walk')));
});

test('only the creator can edit a challenge', async () => {
  await assertFails(updateDoc(doc(as('alice'), 'challenges/c1'), { title: 'Mine now' }));
  await assertSucceeds(updateDoc(doc(as('bob'), 'challenges/c1'), { title: 'Renamed' }));
  await assertFails(setDoc(doc(as('alice'), 'challenges/c2'), { creatorUid: 'bob', title: 'Fake' }));
});

test('participants can only join as themselves, starting at 0', async () => {
  await assertSucceeds(setDoc(doc(as('carol'), 'challenges/c1/participants/carol'), { progress: 0 }));
  await assertFails(setDoc(doc(as('carol'), 'challenges/c1/participants/dave'), { progress: 0 }));
  await assertFails(setDoc(doc(as('erin'), 'challenges/c1/participants/erin'), { progress: 9999 }));
});

test('progress can only go up, and only for yourself', async () => {
  await assertSucceeds(updateDoc(doc(as('alice'), 'challenges/c1/participants/alice'), { progress: 150 }));
  await assertFails(updateDoc(doc(as('alice'), 'challenges/c1/participants/alice'), { progress: 10 }));
  await assertFails(updateDoc(doc(as('bob'), 'challenges/c1/participants/alice'), { progress: 500 }));
});
