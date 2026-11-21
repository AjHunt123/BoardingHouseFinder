# Changes from the original proposal

| Proposal | Delivered | Reason |
|---|---|---|
| Native mobile app out of scope | Native Kotlin (Jetpack Compose) Android app for all three roles | Needed for real proximity geofencing. **Confirm this with the instructor.** |
| MySQL database | Firebase Firestore (Spark plan) | Free, no card, approved by instructor |
| BCrypt password hashing | Firebase Authentication hashing | No password code to maintain; same security goal |
| Google Maps | OpenStreetMap (Leaflet on web, osmdroid on Android) | Google Maps needs a billing account |
| Photo storage in Firebase Storage | Cloudinary free plan (unsigned preset) | Storage needs a paid plan |
| Not in proposal | Proximity alerts (Android Geofencing API, 300 m default, opt-in) | Extra feature; privacy rules in `security.md` |
| Not in proposal | Readable Firestore ids (`house-20261121-074244-a1nt`) | Easier to inspect in the console |
| Not in proposal | Dev-only demo login selector | Faster demos; absent in production |

## Not implemented / future work
Android reviews and compare screens (available on web), web "Near me" page, push notifications through Firebase Cloud Messaging, uploaded verification documents, real-device geofence tuning, multi-instance suspension store, Google sign-in.
