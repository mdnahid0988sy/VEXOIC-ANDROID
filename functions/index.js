const functions = require("firebase-functions/v1");
const admin = require("firebase-admin");

admin.initializeApp({
  databaseURL:
    "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/"
});

const db = admin.database();

const ADMIN_UID = "m3fZtpCcXibxOwCQK7sgXURSvFz2";

// নতুন অ্যাকাউন্টে ২ দিনের Free Trial
exports.createFreeTrial = functions.auth.user().onCreate(async (user) => {
  const ref = db.ref("subscriptions/" + user.uid);

  const now = Date.now();

  await ref.transaction((current) => {
    if (current !== null) return;

    return {
      plan: "trial",
      status: "active",
      startedAt: now,
      expiresAt: now + (2 * 24 * 60 * 60 * 1000)
    };
  });
});

// Premium Status যাচাই
exports.getAccessStatus = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError(
      "unauthenticated",
      "Login required."
    );
  }

  const uid = context.auth.uid;

  const snapshot = await db.ref("subscriptions/" + uid).get();
  const subscription = snapshot.val();

  if (!subscription) {
    return {
      active: false,
      plan: "none"
    };
  }

  const active =
    subscription.status === "active" &&
    Number(subscription.expiresAt) > Date.now();

  return {
    active,
    plan: subscription.plan,
    expiresAt: subscription.expiresAt || null
  };
});

// Admin Premium চালু করবে
exports.grantPremium = functions.https.onCall(async (data, context) => {
  if (!context.auth || context.auth.uid !== ADMIN_UID) {
    throw new functions.https.HttpsError(
      "permission-denied",
      "Admin access required."
    );
  }

  const uid = data.uid;
  const days = Number(data.days);

  if (
    typeof uid !== "string" ||
    ![7, 30].includes(days)
  ) {
    throw new functions.https.HttpsError(
      "invalid-argument",
      "Invalid user or package."
    );
  }

  const user = await admin.auth().getUser(uid);

  const now = Date.now();
  const expiresAt = now + days * 24 * 60 * 60 * 1000;

  await db.ref("subscriptions/" + uid).set({
    plan: days + "_days",
    status: "active",
    startedAt: now,
    expiresAt: expiresAt
  });

  return {
    success: true,
    expiresAt: expiresAt
  };
});