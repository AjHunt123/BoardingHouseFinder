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
