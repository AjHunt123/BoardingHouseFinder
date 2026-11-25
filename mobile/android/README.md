# BoardingHouse Finder – Android app (Kotlin + Jetpack Compose)

Native student app. It talks to the same Spring Boot backend as the website; all business rules stay in the backend.

## One-time setup
1. In the repo's `mobile/android` folder, open (or create) `local.properties` (git-ignored) and add:
   ```
   API_BASE_URL=https://YOUR-CODESPACE-8080.app.github.dev
   FIREBASE_WEB_API_KEY=your-firebase-web-api-key
   GOOGLE_WEB_CLIENT_ID=1234567890-abc.apps.googleusercontent.com
   CLOUDINARY_CLOUD_NAME=your-cloud-name
   CLOUDINARY_UPLOAD_PRESET=your-unsigned-preset
   ```
   The two CLOUDINARY lines are for landlord photo upload (same values as the website's `.env.local`). No quotes. Keep the file out of Git.
2. In Codespaces, start the backend, then in the **Ports** tab set port **8080** visibility to **Public**.
3. `AndroidManifest.xml` needs the INTERNET and ACCESS_NETWORK_STATE permissions (already in the provided file).
4. In Android Studio: **File > Sync Project with Gradle Files**, then press Run.

### Google sign-in (optional but recommended)
1. Firebase console > Authentication > Sign-in method > turn on **Google**.
2. Firebase console > Project settings > Your apps > **Add Android app**: package `com.boardinghousefinder.app`, and add your debug **SHA-1** (run `./gradlew signingReport` in `mobile/android`). You do not need to add `google-services.json`.
3. Google Cloud console > APIs & Services > Credentials: copy the **Web client (auto created by Google Service)** client ID into `GOOGLE_WEB_CLIENT_ID` above.
4. Sync Gradle and run. Without this line the "Continue with Google" button explains what is missing; email/password login still works.

## Try it
Log in with a demo account (picker on the login screen, password `Demo123!`) – e.g. the student account. Browse, search, save, open a listing, send a reservation, then cancel it under Reservations.

## Notes
- Login uses Firebase's REST API, so no `google-services.json` is needed.
- Administrators have an **Activity** tab: who is online now, all users with online/offline, and recent activity.
- If the Codespace restarts, its URL stays the same but the port may go back to Private.
