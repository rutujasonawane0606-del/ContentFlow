# ContentFlow — Google Play Store Release Checklist

## 1. Unique App ID & Feedback Support Email
- **`applicationId`**: Currently `"com.contentflow.app"` in `androidApp/build.gradle.kts` so it matches your `androidApp/google-services.json` Firebase config. If Google Play Console says `"com.contentflow.app"` is already taken when creating your app listing, add the new package name in Firebase Console, replace `androidApp/google-services.json`, and update `-Pcontentflow.applicationId=com.<yourname>.contentflow` (or update `defaultConfig.applicationId`). **Do not change `applicationId` after your first Play Console upload.**
- **Support Email**: Configured as `appstudio.support1@gmail.com` via `ContentFlowSupportConfig.SUPPORT_EMAIL` in `AccountSyncViewModel.kt`.

## 2. Generate Upload Keystore (One-Time)
Run inside the project root:
```bash
keytool -genkey -v -keystore release-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias contentflow_upload
```
Copy `keystore.properties.example` to `keystore.properties` and fill in your passwords. Keep `release-upload.jks` backed up safely — `keystore.properties` and `*.jks` are git-ignored.

## 3. Build Signed Release Bundle (`.aab`)
`release` build already enables **`isMinifyEnabled = true`** and **`isShrinkResources = true`** with `androidApp/proguard-rules.pro`.
```bash
./gradlew :androidApp:bundleRelease
```
Upload `androidApp/build/outputs/bundle/release/androidApp-release.aab` to Play Console (start with **Internal Testing** track).

## 4. Play Console Policy Declarations
- **Privacy Policy URL**: Required in Play Console & Store Listing.
- **Data Safety Form**: Declare optional Firebase Auth/Sync (if `androidApp/google-services.json` is enabled) and Camera / Microphone / Reminders usage.
- **App Content Permissions**:
  - `CAMERA` & `RECORD_AUDIO`: Used for the Teleprompter video recorder and voice-to-text dictation.
  - `SCHEDULE_EXACT_ALARM`: Used for exact-time content publishing reminders.
- **Account Deletion**: In-app **Delete Account** is wired in `AccountSyncScreen` (deletes Firebase Auth user + Firestore collections while preserving local scripts). Also provide your web deletion request URL in Play Console Data Safety.

## 5. Adding Subscriptions Later (v1.1+)
- Keep v1.0.0 as **Free ($0 download)**; Play Store allows adding In-App Subscriptions in later updates.
- Increment `versionCode` & `versionName` in `androidApp/build.gradle.kts` while keeping `applicationId` unchanged.
- Never lock/delete scripts created by v1.0 users when introducing Pro tiers.
