/**
 * Khaata push server.
 *
 * The app writes a document to `notifications/` whenever something should alert another user
 * (friend request, bill added/edited/deleted, settle up). This script listens to that collection,
 * looks up the recipient's FCM tokens (users/{uid}/devices/*), sends the push, and deletes the request.
 *
 * Run:  npm install && node index.js
 * Auth: put the Firebase service-account key at ./serviceAccountKey.json, or point
 *       GOOGLE_APPLICATION_CREDENTIALS at it.
 */
const admin = require('firebase-admin');
const path = require('path');

const keyPath = process.env.GOOGLE_APPLICATION_CREDENTIALS || path.join(__dirname, 'serviceAccountKey.json');
admin.initializeApp({ credential: admin.credential.cert(require(keyPath)) });

const db = admin.firestore();
const CHANNEL_ID = 'khaata_default';
const MAX_AGE_MS = 24 * 60 * 60 * 1000; // don't push stale items after long downtime
const INVALID_TOKEN_CODES = new Set([
  'messaging/registration-token-not-registered',
  'messaging/invalid-registration-token',
]);

/** Spam guard: a push is only legitimate between friends (or for the friend request itself). */
async function isAllowed(n) {
  const [a, b] = [n.fromId, n.toId].sort();
  const snap = await db.collection('friendships').doc(`${a}_${b}`).get();
  if (!snap.exists) return false;
  const f = snap.data();
  if (f.status === 'accepted') return true;
  return n.type === 'friend_request' && f.requesterId === n.fromId;
}

async function handle(doc) {
  const n = doc.data();
  try {
    if (!n.toId || !n.fromId || !n.title) return await doc.ref.delete();
    if (Date.now() - (n.createdAt || 0) > MAX_AGE_MS) return await doc.ref.delete();
    if (!(await isAllowed(n))) {
      console.warn(`dropped ${doc.id}: ${n.fromId} -> ${n.toId} are not connected`);
      return await doc.ref.delete();
    }

    const devices = await db.collection('users').doc(n.toId).collection('devices').get();
    const tokens = devices.docs.map((d) => d.id);
    if (tokens.length) {
      const res = await admin.messaging().sendEachForMulticast({
        tokens,
        notification: { title: n.title, body: n.body || '' },
        data: { type: String(n.type || ''), refId: String(n.refId || '') },
        android: { priority: 'high', notification: { channelId: CHANNEL_ID } },
      });
      // Clean up tokens that are no longer valid (app uninstalled, logged out...).
      const stale = [];
      res.responses.forEach((r, i) => {
        if (!r.success) console.warn(`  token ${i} failed: ${r.error && r.error.code} - ${r.error && r.error.message}`);
        if (!r.success && INVALID_TOKEN_CODES.has(r.error && r.error.code)) stale.push(devices.docs[i].ref.delete());
      });
      await Promise.all(stale);
      // Failures that aren't dead tokens (e.g. missing IAM permission) shouldn't silently drop the push:
      // keep the request so a restart retries it (it still ages out after MAX_AGE_MS).
      if (res.failureCount > stale.length) return console.error(`kept ${doc.id} for retry`);
      console.log(`sent ${doc.id} (${n.type}) to ${res.successCount}/${tokens.length} device(s)`);
    } else {
      console.log(`no devices for ${n.toId}; skipping ${doc.id}`);
    }
    await doc.ref.delete();
  } catch (err) {
    // Leave the doc in place: the next restart retries it (until it ages out).
    console.error(`failed ${doc.id}:`, err.message);
  }
}

function listen(attempt = 0) {
  const unsubscribe = db.collection('notifications').onSnapshot(
    (snapshot) => {
      attempt = 0;
      snapshot.docChanges().forEach((c) => { if (c.type === 'added') handle(c.doc); });
    },
    (err) => {
      const wait = Math.min(30_000, 1_000 * 2 ** attempt);
      console.error(`listener error: ${err.message}; retrying in ${wait / 1000}s`);
      unsubscribe();
      setTimeout(() => listen(attempt + 1), wait);
    },
  );
}

listen();
console.log('Khaata push server running. Waiting for notification requests...');
