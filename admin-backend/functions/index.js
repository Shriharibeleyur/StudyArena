/**
 * StudyArena Admin — Reference Firebase Cloud Functions (2nd Gen)
 *
 * Deploy separately from a trusted Node.js environment:
 *   firebase deploy --only functions
 *
 * Uses named Firestore database:
 *   ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3
 */

const { onCall, HttpsError } = require('firebase-functions/v2/https');
const { onDocumentCreated, onDocumentUpdated } = require('firebase-functions/v2/firestore');
const { initializeApp } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore, FieldValue } = require('firebase-admin/firestore');

initializeApp();
const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || 'ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3';
const db = getFirestore(DATABASE_ID);

function assertRole(request, allowedRoles) {
  if (!request.auth) {
    throw new HttpsError('unauthenticated', 'Authentication required.');
  }
  const role = request.auth.token.adminRole || '';
  if (!allowedRoles.includes(role)) {
    throw new HttpsError('permission-denied', 'Insufficient administrator privileges.');
  }
  return role;
}

exports.assignAdminRole = onCall(async (request) => {
  const callerRole = assertRole(request, ['super_admin']);
  const { targetUid, role, reason } = request.data || {};
  const allowed = ['super_admin', 'content_manager', 'moderator', 'analytics_viewer', 'revoke'];

  if (!targetUid || !allowed.includes(role)) {
    throw new HttpsError('invalid-argument', 'Valid targetUid and role are required.');
  }

  const user = await getAuth().getUser(targetUid);
  const claims = { ...(user.customClaims || {}) };
  if (role === 'revoke') delete claims.adminRole;
  else claims.adminRole = role;

  await getAuth().setCustomUserClaims(targetUid, claims);
  await getAuth().revokeRefreshTokens(targetUid);

  await db.collection('adminProfiles').doc(targetUid).set({
    userId: targetUid,
    displayName: user.displayName || 'StudyArena Admin',
    adminRole: role === 'revoke' ? 'revoked' : role,
    activeFlag: role !== 'revoke',
    updatedAt: FieldValue.serverTimestamp(),
  }, { merge: true });

  await db.collection('adminActivityLogs').add({
    adminId: request.auth.uid,
    adminRole: callerRole,
    action: role === 'revoke' ? 'REVOKE_ADMIN_ROLE' : 'ASSIGN_ADMIN_ROLE',
    module: 'administrators',
    targetId: targetUid,
    reason: String(reason || '').slice(0, 400),
    status: 'SUCCESS',
    changesSummary: `adminRole -> ${role}`,
    createdAt: FieldValue.serverTimestamp(),
  });

  return { ok: true, targetUid, role };
});

exports.updateStudentSuspension = onCall(async (request) => {
  const callerRole = assertRole(request, ['super_admin', 'moderator']);
  const { targetUid, suspend, reason } = request.data || {};
  if (!targetUid || typeof suspend !== 'boolean') {
    throw new HttpsError('invalid-argument', 'targetUid and boolean suspend are required.');
  }
  if (suspend && (!reason || String(reason).trim().length < 5)) {
    throw new HttpsError('invalid-argument', 'A suspension reason of at least 5 characters is required.');
  }

  await db.collection('users').doc(targetUid).set({
    suspendedFlag: suspend,
    suspensionReason: suspend ? String(reason).trim().slice(0, 300) : '',
    updatedAt: FieldValue.serverTimestamp(),
  }, { merge: true });

  if (suspend) {
    await getAuth().revokeRefreshTokens(targetUid);
  }

  await db.collection('adminActivityLogs').add({
    adminId: request.auth.uid,
    adminRole: callerRole,
    action: suspend ? 'SUSPEND_STUDENT' : 'RESTORE_STUDENT',
    module: 'users',
    targetId: targetUid,
    reason: String(reason || 'Restored by moderator').slice(0, 400),
    status: 'SUCCESS',
    changesSummary: `suspendedFlag -> ${suspend}`,
    createdAt: FieldValue.serverTimestamp(),
  });

  return { ok: true };
});

// Maintain aggregate counters automatically so dashboard never scans entire user DB
exports.onUserCreatedAggregate = onDocumentCreated(
  { document: 'users/{userId}', database: DATABASE_ID },
  async () => {
    await db.collection('platformAnalytics').doc('summary').set({
      totalStudents: FieldValue.increment(1),
      updatedAt: FieldValue.serverTimestamp(),
    }, { merge: true });
  }
);

exports.onBattleUpdatedAggregate = onDocumentUpdated(
  { document: 'battleRooms/{roomId}', database: DATABASE_ID },
  async (event) => {
    const before = event.data.before.data();
    const after = event.data.after.data();
    if (before.status !== 'IN_PROGRESS' && after.status === 'IN_PROGRESS') {
      await db.collection('platformAnalytics').doc('summary').set({
        activeBattles: FieldValue.increment(1),
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
    } else if (before.status === 'IN_PROGRESS' && after.status !== 'IN_PROGRESS') {
      await db.collection('platformAnalytics').doc('summary').set({
        activeBattles: FieldValue.increment(-1),
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
    }
  }
);

// Verified payment webhook placeholder — attach Razorpay/Play Billing signature check before enabling
exports.recordVerifiedPayment = onCall(async (request) => {
  assertRole(request, ['super_admin']);
  throw new HttpsError(
    'failed-precondition',
    'Connect a verified Razorpay or Google Play Billing server webhook to record paid transactions.'
  );
});
