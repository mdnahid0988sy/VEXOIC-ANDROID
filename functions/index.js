
const functions = require("firebase-functions/v1");
const admin = require("firebase-admin");

admin.initializeApp({
  databaseURL:
    "https://vexoic-d3960-default-rtdb.asia-southeast1.firebasedatabase.app/"
});

const db = admin.database();

const ADMIN_UID = "m3fZtpCcXibxOwCQK7sgXURSvFz2";

// নতুন অ্যাকাউন্টে একবার ২ দিনের Free Trial
exports.createFreeTrial = functions.auth.user().onCreate(async (user) => {
  const now = Date.now();

  await db.ref("subscriptions/" + user.uid).transaction((current) => {
    if (current !== null) return;

    return {
      plan: "trial",
      status: "active",
      startedAt: now,
      expiresAt: now + 2 * 24 * 60 * 60 * 1000
    };
  });
});

// Premium Status
exports.getAccessStatus = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError(
      "unauthenticated",
      "Login required."
    );
  }

  const snapshot = await db.ref(
    "subscriptions/" + context.auth.uid
  ).get();

  const sub = snapshot.val();

  if (!sub) {
    return { active: false, plan: "none", expiresAt: null };
  }

  const active =
    sub.status === "active" &&
    Number(sub.expiresAt) > Date.now();

  return {
    active,
    plan: sub.plan || "none",
    expiresAt: sub.expiresAt || null
  };
});

// ইউজারের Premium Request
exports.submitPremiumRequest = functions.https.onCall(
  async (data, context) => {
    if (!context.auth) {
      throw new functions.https.HttpsError(
        "unauthenticated",
        "Login required."
      );
    }

    const uid = context.auth.uid;
    const days = Number(data.days);
    const paymentMethod = String(
      data.paymentMethod || ""
    ).toLowerCase();

    const transactionId = String(
      data.transactionId || ""
    ).trim().replace(/[^a-zA-Z0-9-]/g, "").slice(0, 64);

    const amount =
      days === 7 ? 160 :
      days === 30 ? 350 : 0;

    if (
      ![7, 30].includes(days) ||
      !["bkash", "nagad"].includes(paymentMethod) ||
      transactionId.length < 5
    ) {
      throw new functions.https.HttpsError(
        "invalid-argument",
        "সঠিক প্যাকেজ, পেমেন্ট মাধ্যম ও Transaction ID দিন।"
      );
    }

    const ref = db.ref("premiumRequests/" + uid);
    const existing = (await ref.get()).val();

    if (existing && existing.status === "pending") {
      throw new functions.https.HttpsError(
        "already-exists",
        "আপনার একটি Request যাচাইয়ের অপেক্ষায় আছে।"
      );
    }

    const user = await admin.auth().getUser(uid);

    await ref.set({
      uid,
      email: user.email || "",
      paymentMethod,
      transactionId,
      days,
      amount,
      status: "pending",
      createdAt: Date.now()
    });

    return { success: true };
  }
);

// Admin Premium Approve
exports.grantPremium = functions.https.onCall(
  async (data, context) => {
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

    const requestRef = db.ref("premiumRequests/" + uid);
    const request = (await requestRef.get()).val();

    if (
      !request ||
      request.status !== "pending" ||
      Number(request.days) !== days
    ) {
      throw new functions.https.HttpsError(
        "failed-precondition",
        "Pending request পাওয়া যায়নি।"
      );
    }

    await admin.auth().getUser(uid);

    const now = Date.now();
    const expiresAt = now + days * 24 * 60 * 60 * 1000;

    await db.ref("subscriptions/" + uid).set({
      plan: days + "_days",
      status: "active",
      startedAt: now,
      expiresAt
    });

    await requestRef.update({
      status: "approved",
      approvedAt: now
    });

    return {
      success: true,
      expiresAt
    };
  }
);
