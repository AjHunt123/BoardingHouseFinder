# System Architecture

```
React web (Codespaces) --\
                          +-- HTTPS + Firebase ID token --> Spring Boot API --Admin SDK--> Firestore
Kotlin Android ----------/                                        |
                                                                  +-- Cloudinary (photos)
Sign-in: Firebase Authentication                                  +-- OpenStreetMap / OpenRouteService
```
Neither client reads or writes Firestore directly (`firebase/firestore.rules` denies all client
access). All business rules live in the API, so web and Android always agree.

## Backend layers (SOLID)
`Controller -> Service interface -> ServiceImpl -> Repository interface -> Firestore implementation`
Controllers handle HTTP and DTOs only. Services hold rules, ownership checks and transactions.
Services depend on interfaces, so storage or routing providers can be swapped without edits.
Geofencing logic stays in its own `geofencing` package.

## Decisions
| Topic | Decision | Why |
|---|---|---|
| Database | Firestore `(default)` database, Spark plan | Approved by instructor; free quota applies to the default database only |
| Auth | Firebase Authentication; backend verifies the ID token and reads the role claim | No password code to write; Google sign-in later |
| Overbooking | Reservation approve/cancel run in a Firestore transaction on the room document | Two requests cannot take the last slot |
| One review per stay | Review document ID = reservation ID | Enforced by the data model |
| Search | Backend loads approved listings (small set) into a memory cache, filters/sorts in Java | Firestore cannot combine price, amenity and distance filters in one query |
| Listing workflow | DRAFT -> PENDING (needs 3+ photos and 1 room) -> APPROVED/REJECTED by an admin; landlords can ARCHIVE | Students only ever see APPROVED listings |
| Ownership | A landlord asking for another landlord's listing gets 404 | Does not reveal that the listing exists |
| Photos | Cloudinary | Firebase Cloud Storage needs a paid plan |
| Maps | OpenStreetMap | Google Maps needs a billing account |
| Dev environment | Web + backend in GitHub Codespaces; Android in Android Studio | Works on any laptop |
| Secrets | Service account JSON stored as a Codespaces secret | Never committed to Git |

## Geofencing: purpose of each fence
- **Listing proximity fence** (default 300 m): on ENTER the Android app notifies a student about a nearby approved listing with open rooms.
- Campus is a reference point for distance only, not a geofence.
- Notification on/off and radius are stored on the device; the server never learns the student's location. `/nearby` does not store or log coordinates.

## Authentication and roles (Phase 2)
- Passwords are handled only by Firebase Authentication (hashed by Firebase, never stored by us).
- The role (STUDENT, LANDLORD, ADMIN) is a Firebase custom claim set by the backend, so it is signed into the login token and cannot be changed by the user.
- `FirebaseTokenAuthenticationFilter` verifies the token on every request; controllers use `@PreAuthorize("hasRole('...')")`. The user's id always comes from the token, never from the request body.
- Administrators cannot self-register; the dev seeder creates the DEMO admin, later phases add admin tools.
- Error responses share one JSON format (401 no/invalid token, 403 wrong role, 400 validation, 409 duplicate).

## Phase 3: listings, search and nearby
- Services are split by who uses them (Interface Segregation): `LandlordListingService`, `ListingModerationService` (admin), `ListingQueryService` (students), `ReferenceDataService`, plus `RoutingService` for distance.
- `geofencing/` holds the distance maths (`GeoMath`) and `NearbyListingService`, separate from other business logic. A listing with no free rooms is never returned by `/nearby`, so the Android app never notifies about it.
- `RoutingService` has one implementation today (`StraightLineRoutingService`); an OpenRouteService version can be added without changing callers (Open/Closed).

## Phase 4A: transactions and notifications
- Business rules for reservations and reviews are written once, in services, against a `DataTransaction` interface (`repository/`). `FirestoreTransactionRunner` runs them as a real Firestore transaction. Services never see Firestore classes (Dependency Inversion), so the rules could be unit-tested with a fake.
- Services are split by user (Interface Segregation): `StudentReservationService`, `LandlordReservationService`, `ReviewService`, `SavedListingService`, `LandlordStatsService`, `NotificationService`.
- Notifications are stored under the user (`users/{uid}/notifications`). Reservation events create them inside the same transaction as the change; listing approval/rejection creates them best-effort afterwards.
- Push notifications (Firebase Cloud Messaging) are an optional later addition; for now apps read `/api/notifications`.

## Phase 4B: administration
- **Landlord verification gate:** a landlord must be VERIFIED before a listing can be submitted for approval. Students therefore only see listings from verified landlords that an administrator also approved.
- **Immediate suspension:** `BlockedAccounts` (in memory) is checked by the security filter on every request, so a suspended user's still-valid token is refused at once. The Firebase login is also disabled and its refresh tokens revoked. Rebuilt from the database on startup. Assumes one backend instance (several instances would need a shared store such as Redis).
- **Moderation:** reports are closed with an action (dismiss, hide the review, suspend the listing). Hiding a review and updating the listing's rating happen in one transaction.
- **Services by role (Interface Segregation):** `LandlordVerificationService` / `LandlordVerificationAdminService`, `AccountAdminService`, `ReviewModerationService`, `ReportService`, `AdminDashboardService`; `ListingModerationService` gained suspend/reinstate.
- Administrators cannot be suspended or deactivated through the API, so the system cannot lock itself out.

## Phase 5: demo data
- `seed/DemoCatalog` holds the fictional data as plain definitions; `DemoDataService` turns it into accounts, listings, reservations, reviews, saved listings and notifications, computing room availability and ratings from the reservations and reviews so everything stays consistent. It writes through the same repositories the API uses.
- `DemoDataStore` (a small interface with a Firestore implementation) covers the few raw writes and the clean-up needed by the seeder. Everything in `seed/`, the demo controllers and the store carry `@Profile("dev")`, so none of it exists in production.
- Seeders run in order: reference data, then the DEMO administrator, then the demo data. A marker document makes restarts safe; reset deletes only demo-owned data.
- Passwords: Firebase Authentication stores and hashes them (scrypt-based); the project never handles password hashes itself, so the original BCrypt requirement is met by Firebase's own hashing.

## Phase 6: web app
- React + TypeScript + Vite in `web/`, developed in Codespaces. Users sign in with the Firebase SDK; the app then sends the Firebase ID token with every API call (`services/api.ts`). The role shown in menus comes from `/api/users/me`; the backend still enforces permissions itself.
- The browser only talks to the Spring Boot API (never to Firestore). In development Vite forwards `/api` to port 8080, so no CORS or backend address is needed.
- The demo account selector is filled from `GET /api/dev/demo-accounts`. In production that endpoint does not exist, so the selector disappears automatically. Choosing an account only fills the form; the user still clicks Log in.
- Route guards (`RequireAuth`, `RequireRole`) send visitors to the right page; they are a convenience, not a security measure.

### Student web pages (Phase 6 step 2)
- Search state is kept in the URL (`utils/filters.ts`), so the browser Back button and shared links work. The default campus (UC Banilad) is always sent so results include distance and travel time.
- The map (`components/ListingsMap.tsx`) uses Leaflet with OpenStreetMap tiles. The detail page draws the listing's geofence radius to explain the Android nearby alert; the actual geofence detection stays in the Android app.
- Saving is optimistic (the heart changes at once and is undone if the API refuses). The compare selection (max 3) is kept in the browser's localStorage; the comparison itself comes from `GET /api/compare`.
- Page tests use a small fake backend (`test/fakeServer.ts`) at the fetch level, so the real API client code is exercised.

## Phase 7-8: Android app and proximity alerts
- `mobile/android` (Kotlin, Jetpack Compose, minSdk 26). Sign-in uses the Firebase Auth REST endpoint, then every call goes to the Spring Boot API with the ID token (OkHttp). No Firebase SDK and no `google-services.json`; the config is in git-ignored `local.properties` -> `BuildConfig`.
- Same palette and screens as the website; staff (landlord/admin) screens live in `StaffApp.kt`. The listing form picks the location on an osmdroid map and uploads photos to Cloudinary with an unsigned preset.
- `geofence/`: `GeofenceManager` registers up to 50 ENTER geofences from `/api/listings/nearby`; `GeofenceReceiver` posts a notification only if the user is logged in, alerts are on, the listing still has free rooms and the 24 h cooldown has passed. Logout or disabling removes the fences.

## Document ids
`DocumentIds.next(prefix)` creates `prefix-yyyyMMdd-HHmmss-xxxx` (Asia/Manila) for houses, reservations, reports, verifications, notifications and campuses, so the Firestore console lists newest records last in creation order. Users keep their Firebase UID; reviews reuse the reservation id.
