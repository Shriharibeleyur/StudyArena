/**
 * StudyArena Admin — Secure One-Time Administrator Provisioning Script
 *
 * SECURITY REQUIREMENTS:
 * - Run EXCLUSIVELY in a trusted server or local operator Node.js environment.
 * - NEVER bundle service account JSON credentials inside the Android app or git repo.
 * - NEVER expose this script as a public HTTP endpoint.
 * - Requires an existing Firebase Authentication UID (does not create accounts or accept emails/passwords).
 *
 * REQUIRED ENVIRONMENT VARIABLES:
 *   GOOGLE_APPLICATION_CREDENTIALS=/secure/path/outside-repo/service-account.json
 *   FIREBASE_PROJECT_ID=gen-lang-client-0379259360
 *   FIRESTORE_DATABASE_ID=ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3
 *
 * USAGE:
 *   Grant / update role:
 *     node provision-admin.js <FIREBASE_USER_UID> <super_admin|content_manager|moderator|analytics_viewer> --confirm
 *
 *   Inspect current role (read-only):
 *     node provision-admin.js <FIREBASE_USER_UID> --verify
 *
 *   Revoke administrator role:
 *     node provision-admin.js <FIREBASE_USER_UID> revoke --confirm
 */

'use strict';

const fs = require('node:fs');
const path = require('node:path');
const admin = require('firebase-admin');
const { getFirestore, FieldValue } = require('firebase-admin/firestore');

const VALID_ROLES = new Set([
  'super_admin',
  'content_manager',
  'moderator',
  'analytics_viewer',
  'revoke',
]);

const DEFAULT_PROJECT_ID = 'gen-lang-client-0379259360';
const DEFAULT_DATABASE_ID = 'ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3';
const UID_PATTERN = /^[a-zA-Z0-9_-]{6,128}$/;

function maskEmail(email) {
  if (!email || !email.includes('@')) return '';
  return email.replace(/(.{2}).*(@.*)/, '$1***$2');
}

function assertTrustedEnvironment() {
  if (typeof window !== 'undefined') {
    throw new Error('This script cannot run in a browser environment.');
  }
  const credPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
  if (!credPath) {
    throw new Error(
      'Missing GOOGLE_APPLICATION_CREDENTIALS environment variable. ' +
      'Point it to your downloaded Firebase service account JSON file stored OUTSIDE the app folder.'
    );
  }
  const resolved = path.resolve(credPath);
  if (!fs.existsSync(resolved)) {
    throw new Error(`Service account file not found at: ${resolved}`);
  }
  const lower = resolved.toLowerCase().replace(/\\/g, '/');
  if (lower.includes('/app/src/') || lower.includes('/public/') || lower.includes('/res/')) {
    throw new Error(
      'SECURITY BLOCK: Service account JSON appears to be inside the client app directory. ' +
      'Move it outside the repository before running this script.'
    );
  }
  return resolved;
}

function parseArgs(argv) {
  const args = argv.slice(2);
  const uid = args[0]?.trim();
  const action = args[1]?.trim();
  const confirm = args.includes('--confirm');
  const isVerify = action === '--verify' || args.includes('--verify');

  if (!uid || !action) {
    throw new Error(
      'Usage:\n' +
      '  node provision-admin.js <FIREBASE_USER_UID> <super_admin|content_manager|moderator|analytics_viewer|revoke> --confirm\n' +
      '  node provision-admin.js <FIREBASE_USER_UID> --verify'
    );
  }
  if (uid.includes('@')) {
    throw new Error('Provide an exact Firebase Authentication UID (not an email address).');
  }
  if (!UID_PATTERN.test(uid)) {
    throw new Error('Invalid Firebase UID format. Copy the exact UID from Firebase Console → Authentication → Users.');
  }
  if (!isVerify && !VALID_ROLES.has(action)) {
    throw new Error(`Invalid role "${action}". Allowed: ${Array.from(VALID_ROLES).join(', ')}`);
  }
  if (!isVerify && !confirm) {
    throw new Error('Safety check: Add --confirm to apply this privileged role change.');
  }
  return { uid, role: action, isVerify };
}

async function main() {
  const { uid, role, isVerify } = parseArgs(process.argv);
  assertTrustedEnvironment();

  const projectId = (process.env.FIREBASE_PROJECT_ID || DEFAULT_PROJECT_ID).trim();
  const databaseId = (process.env.FIRESTORE_DATABASE_ID || DEFAULT_DATABASE_ID).trim();

  admin.initializeApp({
    credential: admin.credential.applicationDefault(),
    projectId,
  });

  const auth = admin.auth();
  const db = getFirestore(databaseId);

  // 1. Verify the Firebase Authentication account exists
  let user;
  try {
    user = await auth.getUser(uid);
  } catch (err) {
    if (err.code === 'auth/user-not-found') {
      throw new Error(`No Firebase Authentication user found with UID "${uid}". Sign in to StudyArena once first.`);
    }
    throw err;
  }

  const existingClaims = user.customClaims || {};
  const previousRole = existingClaims.adminRole || '(none)';

  // Read-only verification mode
  if (isVerify) {
    const profileSnap = await db.collection('adminProfiles').doc(user.uid).get();
    console.log('--- Administrator Status Check ---');
    console.log('Project ID     :', projectId);
    console.log('Database ID    :', databaseId);
    console.log('UID            :', user.uid);
    console.log('Account Status :', user.disabled ? 'DISABLED' : 'ACTIVE');
    console.log('Email (masked) :', maskEmail(user.email));
    console.log('Custom Claims  :', JSON.stringify(existingClaims));
    console.log('adminProfile   :', profileSnap.exists ? JSON.stringify(profileSnap.data()) : '(not found)');
    return;
  }

  if (user.disabled && role !== 'revoke') {
    throw new Error(`Account "${user.uid}" is disabled in Firebase Auth. Enable it before granting admin privileges.`);
  }

  // 2. Preserve all unrelated existing custom claims
  const nextClaims = { ...existingClaims };
  if (role === 'revoke') {
    delete nextClaims.adminRole;
  } else {
    nextClaims.adminRole = role;
  }

  const claimsByteSize = Buffer.byteLength(JSON.stringify(nextClaims), 'utf8');
  if (claimsByteSize > 1000) {
    throw new Error(`Custom claims payload (${claimsByteSize} bytes) exceeds Firebase's 1000-byte limit.`);
  }

  // 3. Apply custom claim and revoke existing refresh tokens so old sessions cannot bypass changes
  await auth.setCustomUserClaims(user.uid, nextClaims);
  await auth.revokeRefreshTokens(user.uid);

  // 4. Mirror role status in adminProfiles (preserving createdAt if profile already exists)
  const profileRef = db.collection('adminProfiles').doc(user.uid);
  const existingProfile = await profileRef.get();

  if (role === 'revoke') {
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
    const payload = {
      userId: user.uid,
      displayName: user.displayName || 'StudyArena Admin',
      emailMasked: maskEmail(user.email),
      adminRole: role,
      activeFlag: true,
      department:
        role === 'super_admin'
          ? 'Platform Operations'
          : role === 'content_manager'
          ? 'Academics'
          : role === 'moderator'
          ? 'Trust & Safety'
          : 'Analytics',
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (!existingProfile.exists) {
      payload.createdAt = FieldValue.serverTimestamp();
    }
    await profileRef.set(payload, { merge: true });
  }

  // 5. Record append-only audit log entry (never stores secrets, passwords, or full emails)
  await db.collection('adminActivityLogs').add({
    adminId: 'server_provisioner',
    adminRole: 'super_admin',
    action: role === 'revoke' ? 'REVOKE_ADMIN_ROLE' : 'PROVISION_ADMIN_ROLE',
    module: 'administrators',
    targetId: user.uid,
    reason: 'One-time trusted Firebase Admin SDK provisioning script',
    status: 'SUCCESS',
    changesSummary: `adminRole: ${previousRole} -> ${role}`,
    createdAt: FieldValue.serverTimestamp(),
  });

  console.log('SUCCESS: Role assignment completed.');
  console.log('UID            :', user.uid);
  console.log('Previous Role  :', previousRole);
  console.log('New Role       :', role === 'revoke' ? '(revoked)' : role);
  console.log('Preserved Other Claims:', Object.keys(nextClaims).filter((k) => k !== 'adminRole').join(', ') || '(none)');
  console.log('Next step: Sign out and sign back in to StudyArena so your ID token refreshes.');
}

main().catch((err) => {
  console.error('ERROR:', err.message);
  process.exit(1);
});
