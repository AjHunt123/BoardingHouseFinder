# Google sign-in and administrator activity monitor

## What was added
| Part | Change |
|---|---|
| Backend | `POST /api/auth/google/complete`; `/api/presence/{login,ping,logout}`; `GET /api/admin/presence[?onlineOnly=true]`, `/api/admin/activity`, `/api/admin/activity/users/{uid}`; `ActivityLogFilter` records successful POST/PUT/PATCH/DELETE; Firestore collections `presence`, `activityLog`, `users/{uid}/activity` |
| Web | "Continue with Google" button, role-choice step, presence pings, admin **Activity** page |
| Android | Google sign-in with Credential Manager + Firebase `signInWithIdp`, role-choice step, presence pings, admin **Activity** tab |

## One-time setup you must do
1. Firebase console > Authentication > Sign-in method > **Google > Enable**.
2. Web: Authentication > Settings > **Authorized domains**: add the host you open the site from.
3. Android: Project settings > Your apps > add Android app `com.boardinghousefinder.app` with your debug SHA-1 (`./gradlew signingReport`). Then copy the **Web client ID** (Google Cloud console > Credentials > "Web client (auto created by Google Service)") into `mobile/android/local.properties` as `GOOGLE_WEB_CLIENT_ID=...`.
4. Restart the backend, `npm install` is not needed for the web (no new packages).

## How online status works
Apps ping every 2 minutes while open. Online = logged in and seen within 5 minutes. Closing a browser tab without logging out shows the person as offline after at most 5 minutes (there is no instant "tab closed" signal). The server writes at most once a minute per user, because the free Firestore plan allows 20,000 writes a day. The admin lists load only when opened or refreshed.

## Test checklist
1. Log in with Google on the web with a new Gmail: you must see "Almost done"; choose Student; you land on the student home.
2. Same on Android.
3. Log in as admin (`admin@boardinghouse.com`) > Activity: the student shows **Online**.
4. As the student, make a reservation; as admin press Refresh > Recent activity shows "Made a reservation request".
5. Log the student out: after Refresh the student shows **Offline**.
