/**
 * StudyArena — One-Time Super Admin Provisioning Script (makeAdmin.js)
 *
 * Designed for Google Cloud Shell (or any trusted Node.js 18+ server environment)
 * using Application Default Credentials — no hardcoded passwords or JSON keys.
 *
 * Assigns:
 *   admin: true
 *   role: 'super_admin'
 *   adminRole: 'super_admin'   (kept in sync for backward compatibility)
 *
 * Usage in Google Cloud Shell:
 *   node makeAdmin.js <FIREBASE_USER_UID> --confirm
 *
 * Read-only check:
 *   node makeAdmin.js <FIREBASE_USER_UID> --verify
 *
 * Revoke admin access:
 *   node makeAdmin.js <FIREBASE_USER_UID> --revoke --confirm
 */

'use strict';

const admin = require('firebase-admin');
const { getFirestore, FieldValue } = require('firebase-admin/firestore');

const PROJECT_ID = (process.env.FIREBASE_PROJECT_ID || 'gen-lang-client-0379259360').trim();
const DATABASE_ID = (
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3'
).trim();

const UID_PATTERN = /^[a-zA-Z0-9_-]{6,128}$/;

function maskEmail(email) {
  if (!email || !email.includes('@')) return '';
  return email.replace(/(.{2}).*(@.*)/, '$1***$2');
}

function parseArgs(argv) {
  const args = argv.slice(2);
  const uid = args.find((a) => !a.startsWith('--'))?.trim();
  const isVerify = args.includes('--verify');
  const isRevoke = args.includes('--revoke');
  const isConfirmed = args.includes('--confirm');

  if (!uid) {
    throw new Error(
      'Missing Firebase User UID.\n' +
      'Usage:\n' +
      '  node makeAdmin.js <FIREBASE_USER_UID> --confirm\n' +
      '  node makeAdmin.js <FIREBASE_USER_UID> --verify\n' +
      '  node makeAdmin.js <FIREBASE_USER_UID> --revoke --confirm'
    );
  }
  if (uid.includes('@') || !UID_PATTERN.test(uid)) {
    throw new Error('Provide an exact Firebase Authentication UID (not an email address).');
  }
  if (!isVerify && !isConfirmed) {
    throw new Error('Safety check: add --confirm to execute this privileged role change.');
  }
  return { uid, isVerify, isRevoke };
}

async function main() {
  if (typeof window !== 'undefined') {
    throw new Error('Refusing to run outside a trusted server environment.');
  }

  const { uid, isVerify, isRevoke } = parseArgs(process.argv);

  // Uses Google Cloud Shell / trusted server Application Default Credentials.
  // Never embeds private keys or service account JSON in code.
  admin.initializeApp({
    credential: admin.credential.applicationDefault(),
    projectId: PROJECT_ID,
  });

  const auth = admin.auth();
  const db = getFirestore(DATABASE_ID);

  // 1. Verify the target Firebase Auth account exists
  let user;
  try {
    user = await auth.getUser(uid);
  } catch (err) {
    if (err.code === 'auth/user-not-found') {
      throw new Error(`No Firebase Authentication user found for UID: ${uid}`);
    }
    throw err;
  }

  const existingClaims = user.customClaims || {};

  if (isVerify) {
    const profile = await db.collection('adminProfiles').doc(user.uid).get();
    console.log('--- StudyArena Admin Claim Check ---');
    console.log('Project ID    :', PROJECT_ID);
    console.log('Database ID   :', DATABASE_ID);
    console.log('UID           :', user.uid);
    console.log('Disabled      :', user.disabled);
    console.log('Email (masked):', maskEmail(user.email));
    console.log('Custom Claims :', JSON.stringify(existingClaims));
    console.log('adminProfile  :', profile.exists ? JSON.stringify(profile.data()) : '(none)');
    return;
  }

  if (user.disabled && !isRevoke) {
    throw new Error(`User ${uid} is disabled in Firebase Auth. Enable the account first.`);
  }

  // 2. Preserve all unrelated existing custom claims
  const nextClaims = { ...existingClaims };
  if (isRevoke) {
    delete nextClaims.admin;
    delete nextClaims.role;
    delete nextClaims.adminRole;
  } else {
    nextClaims.admin = true;
    nextClaims.role = 'super_admin';
    nextClaims.adminRole = 'super_admin';
  }

  const bytes = Buffer.byteLength(JSON.stringify(nextClaims), 'utf8');
  if (bytes > 1000) {
    throw new Error(`Merged custom claims (${bytes} bytes) exceed Firebase's 1000-byte limit.`);
  }

  // 3. Apply claims and revoke stale refresh tokens
  await auth.setCustomUserClaims(user.uid, nextClaims);
  await auth.revokeRefreshTokens(user.uid);

  // 4. Update adminProfiles mirror (preserve createdAt if doc already exists)
  const profileRef = db.collection('adminProfiles').doc(user.uid);
  const existingProfile = await profileRef.get();

  if (isRevoke) {
    await profileRef.set(
      {
        userId: user.uid,
        adminRole: 'revoked',
        activeFlag: false,
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
  } else {
    const profileData = {
      userId: user.uid,
      displayName: user.displayName || 'StudyArena Super Admin',
      emailMasked: maskEmail(user.email),
      adminRole: 'super_admin',
      department: 'Platform Operations',
      activeFlag: true,
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (!existingProfile.exists) {
      profileData.createdAt = FieldValue.serverTimestamp();
    }
    await profileRef.set(profileData, { merge: true });
  }

  // 5. Append immutable audit log entry
  await db.collection('adminActivityLogs').add({
    adminId: 'cloud_shell_provisioner',
    adminRole: 'super_admin',
    action: isRevoke ? 'REVOKE_SUPER_ADMIN' : 'GRANT_SUPER_ADMIN',
    module: 'administrators',
    targetId: user.uid,
    reason: 'One-time trusted makeAdmin.js execution',
    status: 'SUCCESS',
    changesSummary: isRevoke
      ? 'Removed admin, role, and adminRole claims'
      : 'Set admin=true, role=super_admin, adminRole=super_admin',
    createdAt: FieldValue.serverTimestamp(),
  });

  console.log('SUCCESS:', isRevoke ? 'Admin privileges revoked.' : 'Super Admin claims assigned.');
  console.log('UID           :', user.uid);
  console.log('Custom Claims :', JSON.stringify(nextClaims));
  console.log('Next step     : Sign out and sign back in to StudyArena to refresh your ID token.');
}

main().catch((err) => {
  console.error('ERROR:', err.message);
  process.exit(1);
});
