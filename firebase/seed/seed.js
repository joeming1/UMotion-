// Upload seed/places.json and seed/routes.json to Firestore.
//
// Real project (once the data is checked):
//   1. Firebase Console > Project settings > Service accounts > Generate new private key.
//      Save it OUTSIDE the repo. Never commit it.
//   2. cd firebase/seed && npm install
//   3. GOOGLE_APPLICATION_CREDENTIALS=/path/to/key.json npm run seed -- <project-id>
//
// Add --prune at the end to also delete places and routes that are no longer in the files.
//
// Local emulator:
//   FIRESTORE_EMULATOR_HOST=127.0.0.1:8080 npm run seed -- demo-umotion
const { initializeApp } = require('firebase-admin/app');
const { getFirestore } = require('firebase-admin/firestore');
const path = require('path');

const projectId = process.argv[2];
const prune = process.argv.includes('--prune');
if (!projectId || projectId.startsWith('--')) {
  console.error('Usage: npm run seed -- <firebase-project-id> [--prune]');
  process.exit(1);
}

initializeApp({ projectId });
const db = getFirestore();

async function inBatches(list, add) {
  for (let i = 0; i < list.length; i += 400) {
    const batch = db.batch();
    list.slice(i, i + 400).forEach((item) => add(batch, item));
    await batch.commit();
  }
}

async function upload(collection, file) {
  const { items } = require(path.join(__dirname, file));
  await inBatches(items, (batch, { id, ...data }) => batch.set(db.collection(collection).doc(id), data));
  console.log(`${collection}: ${items.length} documents written`);

  // Documents from an older version of the file would still show up in the app.
  const ids = new Set(items.map((item) => item.id));
  const old = (await db.collection(collection).listDocuments()).filter((doc) => !ids.has(doc.id));
  if (old.length === 0) return;
  if (prune) {
    await inBatches(old, (batch, doc) => batch.delete(doc));
    console.log(`${collection}: ${old.length} old documents deleted`);
  } else {
    console.log(`${collection}: ${old.length} old documents are not in ${file}. Add --prune to delete them.`);
  }
}

(async () => {
  await upload('places', 'places.json');
  await upload('routes', 'routes.json');
})().catch((err) => {
  console.error(err);
  process.exit(1);
});
