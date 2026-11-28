const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onValueCreated } = require("firebase-functions/v2/database");
const admin = require("firebase-admin");

admin.initializeApp();

const AUTHORIZED_ADMIN_EMAIL = "amirhamja901397@gmail.com";

/**
 * Verifies the caller's verified email against AUTHORIZED_ADMIN_EMAIL
 * and sets Firebase Custom Claim { admin: true } server-side.
 */
exports.syncAdminClaim = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const { uid, token } = request.auth;
  const email = (token.email || "").toLowerCase();
  const verified = token.email_verified === true;

  if (email === AUTHORIZED_ADMIN_EMAIL && verified) {
    await admin.auth().setCustomUserClaims(uid, { admin: true });
    await admin.database().ref(`users/${uid}`).update({
      role: "admin",
      status: "active",
      updatedAt: admin.database.ServerValue.TIMESTAMP,
    });
    return { admin: true, email };
  }

  if (token.admin === true) {
    await admin.auth().setCustomUserClaims(uid, { admin: false });
  }
  return { admin: false };
});

/**
 * Admin-only callable function to suspend, activate, or restore a user account
 * and revoke refresh tokens when suspended.
 */
exports.adminUpdateUserStatus = onCall(async (request) => {
  if (!request.auth || request.auth.token.admin !== true) {
    throw new HttpsError("permission-denied", "Verified admin claim required.");
  }

  const { targetUid, status } = request.data || {};
  if (!targetUid || (status !== "active" && status !== "suspended")) {
    throw new HttpsError("invalid-argument", "Invalid targetUid or status.");
  }

  await admin.database().ref(`users/${targetUid}`).update({
    status,
    updatedAt: admin.database.ServerValue.TIMESTAMP,
  });

  if (status === "suspended") {
    await admin.auth().revokeRefreshTokens(targetUid);
  }

  return { success: true, targetUid, status };
});

/**
 * Automatically dispatches FCM notifications queued by an Admin in RTDB notifications_outbox.
 */
exports.dispatchAdminNotification = onValueCreated(
  "/notifications_outbox/{notifId}",
  async (event) => {
    const payload = event.data.val();
    if (!payload || !payload.title || !payload.body) return;

    const targetUid = payload.targetUid || "all";
    const tokens = [];

    if (targetUid === "all") {
      const usersSnap = await admin.database().ref("users").once("value");
      usersSnap.forEach((child) => {
        const token = child.child("fcmToken").val();
        if (token) tokens.push(token);
      });
    } else {
      const tokenSnap = await admin.database().ref(`users/${targetUid}/fcmToken`).once("value");
      if (tokenSnap.val()) tokens.push(tokenSnap.val());
    }

    if (tokens.length === 0) return;

    await admin.messaging().sendEachForMulticast({
      tokens,
      notification: {
        title: String(payload.title),
        body: String(payload.body),
      },
      data: {
        type: String(payload.type || "admin_alert"),
      },
    });
  }
);
