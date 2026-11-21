# Security notes

## Principles
- **One gate.** Web and Android only talk to the Spring Boot API. `firebase/firestore.rules` denies all direct client access.
- **Identity from the token.** Every request carries a Firebase ID token; the filter verifies it. The user id and role come from the token (role is a signed custom claim), never from the request body.
- **Roles enforced on the server** with `@PreAuthorize`. Route guards in web/Android only hide screens.
- **Ownership checks in services.** A landlord asking for another landlord's listing/reservation gets 404; a student can only cancel or review their own reservation.
- **Suspended users are refused immediately** (BlockedAccounts check on every request, Firebase login disabled, refresh tokens revoked).
- **Passwords** are handled only by Firebase Authentication (hashed by Firebase).

## Endpoint access matrix
| Area | Endpoints | Who |
|---|---|---|
| Public | `POST /api/auth/register`, `/api/health/**`, Swagger (dev only) | anyone |
| Dev only (profile `dev`) | `/api/dev/login`, `/api/dev/demo-accounts`, `/api/admin/dev/reset-demo` | not present in production |
| Any signed-in user | `/api/users/me`, `/api/notifications/**`, `/api/listings`, `/api/listings/{id}`, `/api/listings/{id}/reviews`, `/api/campuses`, `/api/amenities` | STUDENT, LANDLORD, ADMIN |
| Student | `/api/reservations/**`, `/api/saved/**`, `/api/compare`, `/api/reviews` (POST), `/api/listings/nearby` | STUDENT |
| Student + Landlord | `/api/reports/**` | STUDENT, LANDLORD |
| Landlord | `/api/landlord/**` (listings, rooms, reservations, stats, verification) | LANDLORD |
| Admin | `/api/admin/**` (dashboard, listings, landlords, users, reports, reviews, reservations, campuses) | ADMIN |

Every controller outside the first two rows carries a class- or method-level `@PreAuthorize`; `anyRequest().authenticated()` is the default for everything else.

## Business-rule protections
- Overbooking: approve/cancel run in a Firestore transaction on the room document.
- One review per stay: review id = reservation id.
- Landlord must be VERIFIED; listing needs 3+ photos and 1 room before admin review.
- Admins cannot be suspended or deactivated through the API.

## Secrets
| Secret | Where it lives | Never |
|---|---|---|
| Firebase service account JSON | Codespaces secret `FIREBASE_SERVICE_ACCOUNT_JSON` | in Git, screenshots, chat |
| Firebase Web API key | `web/.env.local`, `mobile/android/local.properties`, env var for backend | committed (these files are git-ignored) |
| Cloudinary | only cloud name + **unsigned** upload preset in the app | the API secret anywhere in an app |
`.gitignore` covers `**/local.properties`, `.env*`, service-account files, keystores, build folders and zips. A scan of the repository found no private key or API key committed.

## Privacy (geofencing)
- The student's position is processed on the phone; `/nearby` does not store or log coordinates.
- Background location is requested only after the student turns on nearby alerts; they can turn it off any time (geofences removed). Logout also removes geofences.
- Notifications are limited to approved listings with free rooms, at most one per listing per 24 h.

## Known limitations (state them honestly in the defense)
- Demo accounts and `Demo123!` exist only in the `dev` profile. Run production with the `prod` profile.
- `BlockedAccounts` is in memory: one backend instance only.
- `/api/health/firestore` is public (status only, no data).
- CORS origins come from `app.cors.allowed-origin-patterns`; restrict it to the real web address before deploying.
- Landlord verification documents are links, not uploaded files.
- The Android app was tested on the emulator only; real-device geofencing may be delayed by battery optimisation.
