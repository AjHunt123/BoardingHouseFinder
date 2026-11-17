# BoardingHouse Finder

Academic project: students find and reserve boarding houses near their campus; landlords manage
listings; administrators verify and moderate. One Spring Boot REST API and one Firebase project
(Firestore + Authentication) serve **both** a React web app and a native Kotlin Android app.

> Status: **Phase 3 - listings, rooms, approval, search filters and the nearby lookup.** Reservations,
> reviews, admin tools, web, Android and geofencing come in later phases.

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
scripts/        test scripts (test-phase2.sh, test-phase3.sh)
web/            React app                         (Phase 6)
mobile/         Kotlin Android app                (Phase 7)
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

## Test Phase 2 and Phase 3

Keep the backend running, open a **second terminal**, go to the repo root, and run:

```
bash scripts/test-phase2.sh     # login and roles:  expect  RESULT: 27 passed, 0 failed
bash scripts/test-phase3.sh     # listings, search, nearby:  expect  RESULT: 82 passed, 0 failed
```

On the first start of Phase 3 the backend log shows `Seeded 16 amenities` and `Seeded 2 campuses`.

Try it by hand in Swagger (port 8080 address + `/swagger-ui.html`): `POST /api/dev/login`, copy the
`idToken`, click **Authorize**, paste it, then try the endpoints. Campus coordinates are approximate map
points: check them on openstreetmap.org and fix them with `PUT /api/admin/campuses/{id}` if needed.

## Demo accounts (DEMO ONLY - never use in production)

| Email | Password | Role |
|---|---|---|
| admin@boardinghouse.com | Demo123! | ADMIN |

More demo accounts are added in Phase 5.
