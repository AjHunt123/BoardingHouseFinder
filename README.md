# BoardingHouse Finder

Academic project: students find and reserve boarding houses near their campus; landlords manage
listings; administrators verify and moderate. One Spring Boot REST API and one Firebase project
(Firestore + Authentication) serve **both** a React web app and a native Kotlin Android app.

> Status: **Phase 9 - final integration.** Backend, React web app (student / landlord / admin) and the native
> Android app (student / landlord / admin, map, proximity alerts) are complete. Start with
> `documentation/demo-script.md` for a guided demonstration and `documentation/test-plan.md` for testing.

## Everything here is free

| Need | Choice | Cost / card |
|---|---|---|
| Database | Firebase Firestore (Spark plan, `(default)` database) | Free, no card |
| Login | Firebase Authentication (Email/Password, Google later) | Free |
| Backend | Spring Boot + Firebase Admin SDK | Free |
| Web development | GitHub Codespaces (React + backend) | Free monthly quota |
| Android | Android Studio, Kotlin | Free |
| Maps | Leaflet / osmdroid + OpenStreetMap | Free, no key |
| Distance / travel time | Straight-line built in; optional OpenRouteService key | Free, no card |
| Photos | Cloudinary Free plan (Firebase Storage needs a paid plan) | Free, no card |
| Geofencing | Android Geofencing API | Free |

## Folder map

```
.devcontainer/  Codespaces setup (Java 21, Maven, Node)
backend/        Spring Boot REST API
scripts/        test scripts (test-phase2.sh ... test-phase5.sh)
web/            React web app (see web/README.md)
mobile/android/ Kotlin + Jetpack Compose Android app (see mobile/android/README.md)
firebase/       Firestore security rules (deny all client access)
documentation/  architecture, data model, API docs
```

## Secrets (Codespaces)

| Secret name | What it is |
|---|---|
| `FIREBASE_SERVICE_ACCOUNT_JSON` | Whole contents of the service account key file (backend admin access) |
| `FIREBASE_WEB_API_KEY` | Firebase Project settings > General > Web API Key. Used only by the dev-only `/api/dev/login` |

A secret added after the codespace was created is only loaded after **Codespaces: Rebuild Container**.
Quick alternative for one terminal session: `export FIREBASE_WEB_API_KEY="your-key"` before starting the backend.

## Run the backend

1. `cd backend` then `mvn spring-boot:run` (first run downloads libraries).
2. Expect the log line `DEMO administrator ready: admin@boardinghouse.com`.
3. Health check: open the forwarded port 8080 address + `/api/health/firestore` (expects `"status":"UP"`).

## Run the tests

Keep the backend running, open a **second terminal**, go to the repo root, and run:

```
bash scripts/test-phase2.sh      # login and roles:          expect  RESULT: 27 passed, 0 failed
bash scripts/test-phase3.sh      # listings, search, nearby: expect  RESULT: 82 passed, 0 failed
bash scripts/test-phase4a.sh     # reservations, reviews...: expect  RESULT: 101 passed, 0 failed
bash scripts/test-phase4b.sh     # admin tools:            expect  RESULT: 139 passed, 0 failed
bash scripts/test-phase5.sh     # demo data + reset:     expect  RESULT: 153 passed, 0 failed
bash scripts/test-all.sh         # runs all five in order and prints a summary
```

Web tests (no backend needed): `cd web && npm test` (104 tests) and `npx tsc --noEmit`.
Android checks: `mobile/android/GEOFENCING_TESTS.md` (8 manual scenarios).

Try it by hand in Swagger (port 8080 address + `/swagger-ui.html`): `POST /api/dev/login`, copy the
`idToken`, click **Authorize**, paste it, then try the endpoints. Campus coordinates are approximate map
points: check them on openstreetmap.org and fix them with `PUT /api/admin/campuses/{id}` if needed.

## DEMO ACCOUNTS (development only)

> **These are DEMO ACCOUNTS for development and academic demonstrations. NEVER use them in production.**
> All of them use the password **`Demo123!`**. They are created automatically when the backend starts in the
> `dev` profile (the default here) and are not created at all in production. Passwords are stored by
> Firebase Authentication, which hashes them itself; no plain-text password is stored anywhere.

| Role | Email | Notes |
|---|---|---|
| ADMIN | admin@boardinghouse.com | Full administrator |
| ADMIN | admin2@boardinghouse.com | Second administrator |
| LANDLORD | landlord1@gmail.com | Verified. Owns Sunrise Boarding House and Banilad Scholars' Lodge; has a pending request and a cancelled one |
| LANDLORD | landlord2@gmail.com | Verified. Owns Cuenco Study Nook (fully booked) and Kasambagan Budget Rooms |
| LANDLORD | landlord3@gmail.com | Verified. Owns Sanciangko Student Dorm and a listing waiting for admin approval |
| LANDLORD | landlord4@gmail.com | Verified. Owns Briones Budget Bedspace and Mandaue Centro Residences |
| LANDLORD | landlord5@gmail.com | **Verification pending** (try the admin queue). Has 2 draft listings |
| STUDENT | student1@gmail.com ... student10@gmail.com | Maria Santos, Juan Dela Cruz, Ana Reyes, Carlo Mendoza, Bea Villanueva, Paolo Garcia, Liza Ramos, Miguel Torres, Katrina Lim, Nico Fernandez. Between them: approved, pending, declined, cancelled and completed reservations, reviews, saved listings and notifications |

Details of the demo listings and what each account demonstrates: `documentation/demo-data.md`.

### Demo login selector (web) and Android
- `GET /api/dev/demo-accounts` (dev only, no login needed) returns the list above with labels. The web login page (Phase 6) fills its dropdown from it: choosing an account only fills in the email and password fields; the user still clicks Login. The endpoint does not exist in production.
- Android: use the same emails and `Demo123!`. Emulator talks to a backend running on your own computer at `http://10.0.2.2:8080`; to reach the Codespaces backend use its forwarded `https://...-8080.app.github.dev` address (set the port to Public).

### Restart and reset
- Restarting the backend never creates duplicates: a marker document records that the demo data exists.
- To put the demo data back to its starting state before a demonstration, log in as an administrator and call `POST /api/admin/dev/reset-demo` (Swagger: Authorize with an admin token, then run it; takes about a minute). It removes only the demo data, never other data.

## Run the web app (Phase 6)
See `web/README.md`. In short: start the backend in one terminal, then in another run
`cd web && echo 'VITE_FIREBASE_API_KEY=your-web-api-key' > .env.local && npm install && npm run dev`
and open port 5173 from the **Ports** tab.

## Run the Android app
See `mobile/android/README.md`. Open `mobile/android` in Android Studio, create `local.properties` (git-ignored)
with `API_BASE_URL`, `FIREBASE_WEB_API_KEY`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_UPLOAD_PRESET`, make the
Codespaces port 8080 **Public**, then Run on an emulator. Set the emulator location in Extended Controls > Location
to test proximity alerts.

## More documentation
| File | Content |
|---|---|
| `documentation/demo-script.md` | 15-minute demonstration walkthrough |
| `documentation/test-plan.md` | All automated and manual tests and how to run them |
| `documentation/security.md` | Roles, endpoint access matrix, secrets, privacy |
| `documentation/proposal-changes.md` | What changed from the original proposal and why |
| `documentation/system-architecture.md`, `database-design.md`, `api-documentation.md`, `demo-data.md` | Design and reference |
