# Nexora

Adult (18+) proximity-based dating and social discovery Android app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Firebase**.

## Download APK

Go to the [**Releases**](../../releases) page of this repository, download the latest **`app-debug.apk`**, and install it on your Android device.

---

## Features

- **Google Sign-In** via Jetpack Credential Manager
- **18+ Onboarding & Safety Setup** with age confirmation, policy acceptance, and profile visibility toggles
- **Approximate Location Zones** using `ACCESS_COARSE_LOCATION` (~5.5 km rounded zone — exact GPS coordinates are never stored)
- **Discover, Likes & Mutual Matches** backed by Cloud Firestore
- **Real-Time Messaging** with typing indicators, read receipts, unread counts, and HTTPS photo link sharing
- **Free-Tier Photo Gallery (Spark Plan)** — Google profile photo + up to 6 HTTPS image links with live previews, reorder (**Set Main**), and swipeable profile gallery (no Blaze billing required)
- **Safety & Moderation** — report users/content, block/unmatch, and an admin moderation screen
- **Dark / Light Theme** persisted with DataStore

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin 2.4 |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM (`ViewModel`, `StateFlow`, Repository pattern) |
| Backend | Firebase Authentication & Cloud Firestore |
| Auth | Jetpack Credential Manager (`GetSignInWithGoogleOption`) |
| Images | Coil |
| Local Prefs | Jetpack DataStore |
| Build | Gradle 9.3.1, AGP 9.1.1, JDK 17 (`minSdk 24`, `compileSdk/targetSdk 37`) |

---

## Free-Tier Firebase Setup (Spark $0 Plan)

Nexora is designed to run on the **Firebase Spark ($0)** plan with no credit card required:

- **Authentication**: Enable **Google** sign-in and register your Android app (`com.aistudio.nexora.qvztkm`) with your keystore's SHA-1 and SHA-256 fingerprints.
- **Cloud Firestore**: Deploy the included zero-trust security rules (`firestore.rules`).
- **Photos**: Stored as validated `https://` URLs (no Firebase Storage bucket required).
- **Optional Future Upgrade**: Ready-to-use `storage.rules` is included if you ever decide to enable Firebase Storage.

Test security rules locally:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
