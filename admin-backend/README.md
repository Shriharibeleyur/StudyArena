# StudyArena Admin — First Super Admin Setup Guide

This guide configures the first **Super Admin** for StudyArena safely using the Firebase Admin SDK in a trusted environment.

## Project Configuration Values

From your existing StudyArena Firebase config (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`):

| Setting | Value |
| :--- | :--- |
| **Firebase Project ID** | `gen-lang-client-0379259360` |
| **Firestore Database ID** | `ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3` |
| **Android Package Name** | `com.aistudio.studyarena.vqmzkr` |
| **Authentication Provider** | Google Sign-In (Credential Manager) |
| **Admin Role Claim Key** | `adminRole` |
| **Super Admin Claim Value** | `super_admin` |

> Never put a Firebase service account JSON file inside `app/` or commit it to Git.

---

## Step 1: Create Your Normal Authentication Account
1. Open the **StudyArena** app (preview or device).
2. Sign in normally with **Continue with Google** using the Google account you want to promote to Super Admin.
3. This creates your standard Firebase Auth user record without affecting any existing student accounts or data.

## Step 2: Find Your Firebase User UID
1. Open the [Firebase Console](https://console.firebase.google.com/) and select project **`gen-lang-client-0379259360`**.
2. Go to **Build → Authentication → Users**.
3. Locate your account in the list and copy the **User UID** (a string like `AbCdEf123456...`).

## Step 3: Download a Service Account Key (Trusted Computer Only)
1. In Firebase Console, go to **Project Settings → Service accounts**.
2. Click **Generate new private key** and save the JSON file **outside** your StudyArena project folder (for example: `~/keys/studyarena-admin-key.json`).

## Step 4: Set Environment Variables & Run the Script
Run these commands on your **local computer** or a **trusted server shell** (requires Node.js 18+):

```bash
cd admin-backend
npm install
```

Set the required environment variables:

**macOS / Linux:**
```bash
export GOOGLE_APPLICATION_CREDENTIALS="$HOME/keys/studyarena-admin-key.json"
export FIREBASE_PROJECT_ID="gen-lang-client-0379259360"
export FIRESTORE_DATABASE_ID="ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3"
```

**Windows (PowerShell):**
```powershell
$env:GOOGLE_APPLICATION_CREDENTIALS="C:\keys\studyarena-admin-key.json"
$env:FIREBASE_PROJECT_ID="gen-lang-client-0379259360"
$env:FIRESTORE_DATABASE_ID="ai-studio-android-studyare-2b97a9e6-1e9d-47d9-9e47-608ebe8a88c3"
```

Grant the **Super Admin** role (replace `<YOUR_UID>` with the UID copied in Step 2):

```bash
node provision-admin.js <YOUR_UID> super_admin --confirm
```

## Step 5: Refresh Your Authentication Session
The script automatically revokes your old refresh tokens so stale sessions cannot remain active.
1. Open StudyArena.
2. Go to **Profile → Settings → Log Out** (or Sign Out).
3. Sign back in with **Continue with Google** using that same account.

Your refreshed ID token now carries `{ adminRole: "super_admin" }`.

## Step 6: Access `/admin/login`
Open the protected Admin Console using either:
- **In-app**: **Profile → Settings → Admin Console**
- **Deep link**: `studyarena://admin/login` or `https://studyarena.app/admin/login`

Tap **Verify Current Account** (or **Sign in with Authorized Google Account**).

## Step 7: Verify Administrator Permissions
From your trusted terminal (read-only check):
```bash
node provision-admin.js <YOUR_UID> --verify
```
Confirm the output shows:
- `Custom Claims : {"adminRole":"super_admin"}`
- `adminProfile` document active in Firestore
- In the app, the **Super Admin** badge appears and all admin sections (including **Feature Controls**, **Administrators**, **Activity Logs**, and **Settings**) are visible.

## Step 8: Revoke Administrator Privileges
To immediately remove admin access while keeping the user's normal student account intact:
```bash
node provision-admin.js <YOUR_UID> revoke --confirm
```
This removes only the `adminRole` custom claim (preserving any unrelated claims), revokes refresh tokens, marks `adminProfiles/{uid}` inactive, and records the revocation in `adminActivityLogs`.

---

## Security Cleanup & Optional Reminders
- Delete the downloaded service account JSON key from your local disk once provisioning is complete, or store it in a secure secrets manager.
- Remember to deploy `admin-backend/firestore.indexes.json` and `admin-backend/functions/index.js` from Firebase CLI when ready for server-side dashboard aggregates and payment webhooks.
- This AI Studio Android build uses **Google Sign-In via Credential Manager** (not Email/Password). If you ever build a separate web portal, you can enable Email/Password + TOTP MFA in **Firebase Console → Authentication**.
