# Google Play Data Safety & Permissions Checklist

## Data Types Collected
| Category | Data Type | Collected | Shared | Purpose | Deletable in App |
|---|---|---|---|---|---|
| Personal Info | Name (display name), Email | Yes | No (email isolated) | Account & profile | Yes |
| Personal Info | Age / Birth Year | Yes | Display optional | 18+ gating & discovery | Yes |
| Location | Approximate location (~5.5 km grid) | Optional | Rounded only | Nearby distance sorting | Yes |
| Messages | In-app messages | Yes | Match recipient only | Core messaging | Yes (soft-delete) |
| Photos | Profile photo URL / Photo Picker | Optional | Public card | Profile identity | Yes |
| App Activity | Likes, matches, favorites, blocks | Yes | Match partner where relevant | Core discovery | Yes |
| Safety | Reports | Yes | Admin moderators only | Abuse prevention | Retained as safety log |

## Security Practices
- Data encrypted in transit (HTTPS/TLS via Firebase SDK).
- Zero-trust Firestore security rules deployed and tested.
- Account deletion mechanism built into **Profile -> Delete Account & Data**.
- External web deletion URL required in Play Console before release.

## Permissions Explanation
- `INTERNET`, `ACCESS_NETWORK_STATE`: Required for Firebase Auth and Cloud Firestore.
- `ACCESS_COARSE_LOCATION`: Optional foreground-only approximate zone calculation. Exact GPS is never requested (`ACCESS_FINE_LOCATION` and `ACCESS_BACKGROUND_LOCATION` are intentionally omitted).
- `POST_NOTIFICATIONS`: Optional runtime permission on Android 13+ for message/match/like alerts.
- **Media Selection**: Uses zero-permission Android Photo Picker (`PickVisualMedia`); broad storage permissions (`READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`) are intentionally omitted.
