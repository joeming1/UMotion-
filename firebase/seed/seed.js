// Upload seed/catalogue.json and seed/badges.json to Firestore.
//
// Real project (Member 3, once):
//   1. Firebase Console > Project settings > Service accounts > Generate new private key.
//      Save it OUTSIDE the repo. Never commit it.
//   2. cd firebase/seed && npm install
//   3. GOOGLE_APPLICATION_CREDENTIALS=/path/to/key.json npm run seed -- <project-id>
//
// Local emulator:
//   FIRESTORE_EMULATOR_HOST=127.0.0.1:8080 npm run seed -- demo-umotion
const { initializeApp } = require('firebase-admin/app');
const { getFirestore } = require('firebase-admin/firestore');
const path = require('path');

const projectId = process.argv[2];
if (!projectId) {
  console.error('Usage: npm run seed -- <firebase-project-id>');
  process.exit(1);
}

initializeApp({ projectId });
const db = getFirestore();

async function upload(collection, file) {
  const { items } = require(path.join(__dirname, file));
  const batch = db.batch();
  for (const { id, ...data } of items) {
    batch.set(db.collection(collection).doc(id), data);
  }
  await batch.commit();
  console.log(`${collection}: ${items.length} documents written`);
}

(async () => {
  await upload('catalogue', 'catalogue.json');
  await upload('badges', 'badges.json');
})().catch((err) => {
  console.error(err);
  process.exit(1);
});
