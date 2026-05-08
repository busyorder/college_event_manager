const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();

exports.checkEventReminders = functions.pubsub
  .schedule("every 1 minutes")
  .onRun(async () => {

    const now = Date.now();
    const usersSnap = await db.collection("users").get();

    for (const userDoc of usersSnap.docs) {

      const uid = userDoc.id;

      // 🔥 get user tokens
      const tokensSnap = await db
        .collection("users")
        .doc(uid)
        .collection("tokens")
        .get();

      const tokens = tokensSnap.docs.map(d => d.id);
      if (tokens.length === 0) continue;

      const eventsSnap = await db
        .collection("users")
        .doc(uid)
        .collection("events")
        .get();

      for (const evDoc of eventsSnap.docs) {

        const ev = evDoc.data();
        const eventTime = ev.dateTimeMillis;
        if (!eventTime) continue;

        const fiveMinBefore = eventTime - 5 * 60 * 1000;

        // =========================
        // 🔔 ONLY 5-MIN REMINDER
        // =========================
        if (!ev.reminder5Sent &&
            now >= fiveMinBefore - 60 * 1000 &&
            now <= fiveMinBefore + 2 * 60 * 1000) {

          await sendToTokens(
            tokens,
            "⏰ Event in 5 minutes",
            ev.name + " will start soon"
          );

          await evDoc.ref.update({ reminder5Sent: true });
        }
      }
    }
    return null;
  });

// =========================
// 🔥 SEND TO USER DEVICES
// =========================
function sendToTokens(tokens, title, body) {
  return admin.messaging().sendEachForMulticast({
    tokens,
    notification: { title, body },
    data: { title, body }
  });
}
