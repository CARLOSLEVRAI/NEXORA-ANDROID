# Nexora — Google Play Release & Firebase Configuration Guide

## 1. Provisioned Firebase Services (Active)
This project is already provisioned with:
- **Firebase Auth** (Google Sign-In via Jetpack Credential Manager)
- **Cloud Firestore Enterprise** (named database ID in `app/src/main/res/values/firebase_applet_config.xml`)
- **Hardened Zero-Trust Security Rules** (`firestore.rules`, tested via `firestore.test.js` and deployed)

## 2. Optional Services Requiring Manual Console Setup
Per environment boundaries, enable these manually in the Firebase / Google Play Console when ready for production:

1. **Email/Password & Phone Auth**:
   - Firebase Console -> Authentication -> Sign-in method -> Enable Email/Password and Phone (configure SMS quota & SHA-256 Play Integrity).
2. **Firebase Storage (Profile Gallery, Chat Photos & Voice Notes)**:
   - Firebase Console -> Storage -> Create bucket -> Add Storage security rules restricting uploads to authenticated owners, size limits (<5 MB images), and MIME checks -> Add `firebase-storage` dependency via BoM.
3. **Firebase Cloud Messaging (Push Notifications)**:
   - Firebase Console -> Project settings -> Cloud Messaging -> Add `firebase-messaging` dependency, create a `FirebaseMessagingService`, store FCM tokens in `/users/{uid}/private/tokens`, and dispatch notifications via Cloud Functions when messages/matches/likes arrive.
4. **Google Play Billing (Nexora Plus)**:
   - Google Play Console -> Monetize -> Subscriptions -> Create `nexora_plus_monthly` and `nexora_plus_annual`.
   - Add `com.android.billingclient:billing-ktx` and implement server-side purchase token verification via Cloud Functions / Play Developer API.
   - Set `BillingConfig.IS_BILLING_CONFIGURED = true` only after real billing & verification succeed.

## 3. Release Signing & App Bundle (.aab)
Signing uses secure environment variables in `app/build.gradle.kts` (never commit keystores or passwords):
```bash
export KEYSTORE_PATH=/secure/path/nexora-upload.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
./gradlew :app:bundleRelease
```
Output: `app/build/outputs/bundle/release/app-release.aab`

Remember to register your **Play App Signing SHA-1 & SHA-256 fingerprints** in Firebase Console -> Project Settings -> Your Android App (`com.aistudio.nexora.qvztkm`) so Google Sign-In works for Play Store builds.

## 4. Play Store Listing Draft
- **Title** (<= 30 chars): `Nexora: Social & Dating`
- **Short Description** (<= 80 chars): `Meet closer. Connect deeper. Adult 18+ proximity dating with privacy first.`
- **Target Age**: `18+` (Mature / Adult social dating)
- **Required Assets**: 512×512 PNG icon (from `nexora_icon_src.jpg`), 1024×500 feature graphic, 2–8 phone screenshots.
- **Compliance**: Host `PRIVACY_POLICY.md`, `TERMS_OF_SERVICE.md`, and a web account-deletion request page on HTTPS before submitting.
