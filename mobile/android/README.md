# BoardingHouse Finder – Android app (Kotlin + Jetpack Compose)

Native student app. It talks to the same Spring Boot backend as the website; all business rules stay in the backend.

## One-time setup
1. In the repo's `mobile/android` folder, open (or create) `local.properties` (git-ignored) and add:
   ```
   API_BASE_URL=https://YOUR-CODESPACE-8080.app.github.dev
   FIREBASE_WEB_API_KEY=your-firebase-web-api-key
   CLOUDINARY_CLOUD_NAME=your-cloud-name
   CLOUDINARY_UPLOAD_PRESET=your-unsigned-preset
   ```
   The two CLOUDINARY lines are for landlord photo upload (same values as the website's `.env.local`). No quotes. Keep the file out of Git.
2. In Codespaces, start the backend, then in the **Ports** tab set port **8080** visibility to **Public**.
3. `AndroidManifest.xml` needs the INTERNET and ACCESS_NETWORK_STATE permissions (already in the provided file).
4. In Android Studio: **File > Sync Project with Gradle Files**, then press Run.

## Try it
Log in with a demo account (picker on the login screen, password `Demo123!`) – e.g. the student account. Browse, search, save, open a listing, send a reservation, then cancel it under Reservations.

## Notes
- Login uses Firebase's REST API, so no `google-services.json` is needed.
- Landlord/admin accounts see a short notice; their tools stay on the website for now.
- If the Codespace restarts, its URL stays the same but the port may go back to Private.
