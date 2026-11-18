# API Documentation

Interactive test page while the backend runs: `/swagger-ui.html` (switched off in production).
Errors always look like: `{"timestamp","status","error","message","path","fieldErrors"}`.
Protected endpoints need the header `Authorization: Bearer <Firebase ID token>`.

## Public / account
| Method | Path | Who | Description |
|---|---|---|---|
| GET | `/api/health/firestore` | public | Writes/reads a test document; 200 = Firestore reachable |
| GET | `/actuator/health` | public | Basic application status |
| POST | `/api/auth/register` | public | Create a STUDENT or LANDLORD account (ADMIN is refused with 403) |
| GET / PUT | `/api/users/me` | logged in | Own profile |
| POST | `/api/dev/login` | dev profile only | Get a token for testing without an app |
| GET | `/api/role-check/{student,landlord,admin}` | by role | Temporary: proves role rules work |

## Reference data
| Method | Path | Who | Description |
|---|---|---|---|
| GET | `/api/amenities` | logged in | Amenity list (ids like `wifi`, `laundry`) |
| GET | `/api/campuses` | logged in | Campus list (ids like `uc-banilad`) |
| POST / PUT | `/api/admin/campuses`, `/api/admin/campuses/{id}` | ADMIN | Add a campus / fix its coordinates |

## Landlord (own listings only; someone else's listing answers 404)
| Method | Path | Description |
|---|---|---|
| POST | `/api/landlord/listings` | Create a DRAFT listing (name, address, latitude, longitude, amenityIds, photoUrls, geofenceRadiusM) |
| GET | `/api/landlord/listings` / `/{id}` | My listings / one listing (any status) |
| PUT | `/api/landlord/listings/{id}` | Replace the details (send the full photo and amenity lists). Not allowed when ARCHIVED or SUSPENDED |
| POST | `/api/landlord/listings/{id}/rooms` | Add a room type (roomType, label, monthlyPrice, totalSlots, optional availableSlots) |
| PUT / DELETE | `/api/landlord/listings/{id}/rooms/{roomId}` | Edit / remove a room type |
| POST | `/api/landlord/listings/{id}/submit` | Send for approval. Needs at least 3 photos and 1 room (DRAFT or REJECTED only) |
| POST | `/api/landlord/listings/{id}/archive` | Archive |

## Administrator
| Method | Path | Description |
|---|---|---|
| GET | `/api/admin/listings?status=PENDING` | Listings by status |
| POST | `/api/admin/listings/{id}/approve` | PENDING -> APPROVED |
| POST | `/api/admin/listings/{id}/reject` | PENDING -> REJECTED, body `{"reason": "..."}` |

## Students (and anyone logged in): APPROVED listings only
| Method | Path | Description |
|---|---|---|
| GET | `/api/listings` | Search: `q, minPrice, maxPrice, roomType, amenityIds (comma list, all required), campusId, maxDistanceM, minRating, sort=NEWEST/PRICE_ASC/PRICE_DESC/DISTANCE/RATING, page, size (max 50)` |
| GET | `/api/listings/{id}` | Details with rooms, photos, amenities and distance to every campus (no landlord id) |
| GET | `/api/listings/nearby?latitude=&longitude=&radius=300` | STUDENT only. Approved listings with free rooms within the radius (50-20000 m), nearest first. Fields: boardingHouseId, name, latitude, longitude, distanceInMeters, monthlyPrice (lowest available room), availableSlots, photos, geofenceRadiusM. The position is never stored or logged |

## Reservations (Phase 4A)
| Method | Path | Who | Description |
|---|---|---|---|
| POST | `/api/reservations` | STUDENT | Request a room: `{listingId, roomId, moveInDate?, message?}`. Needs a free slot; one active request per student and room |
| GET | `/api/reservations/mine` | STUDENT | My reservations, newest first |
| POST | `/api/reservations/{id}/cancel` | STUDENT | Cancel a PENDING or APPROVED reservation (an approved one gives its slot back) |
| GET | `/api/landlord/reservations?status=` | LANDLORD | Requests for my listings. Student name always; contact number only once approved |
| POST | `/api/landlord/reservations/{id}/approve` | LANDLORD | PENDING -> APPROVED, takes one slot (atomic, no overbooking) |
| POST | `/api/landlord/reservations/{id}/decline` | LANDLORD | PENDING -> DECLINED, optional body `{"note": "..."}` |
| POST | `/api/landlord/reservations/{id}/complete` | LANDLORD | APPROVED -> COMPLETED, slot becomes free |
| GET | `/api/landlord/stats` | LANDLORD | Listings and reservations by status, slots, average rating |

## Notifications, reviews, favorites (Phase 4A)
| Method | Path | Who | Description |
|---|---|---|---|
| GET | `/api/notifications` | logged in | My latest 50 notifications, newest first |
| GET | `/api/notifications/unread-count` | logged in | `{"unread": n}` |
| POST | `/api/notifications/{id}/read`, `/api/notifications/read-all` | logged in | Mark read (204) |
| POST | `/api/reviews` | STUDENT | `{reservationId, rating 1-5, reviewText?}`. Only for APPROVED/COMPLETED stays, once per stay |
| GET | `/api/listings/{id}/reviews` | logged in | Visible reviews of an approved listing (names shortened, e.g. "Maria S.") |
| GET | `/api/saved` | STUDENT | My saved (still approved) listings |
| PUT / DELETE | `/api/saved/{listingId}` | STUDENT | Save / unsave (204) |
| GET | `/api/compare?ids=a,b,c` | STUDENT | Details of 1-3 approved listings side by side |

## Landlord verification (Phase 4B)
| Method | Path | Who | Description |
|---|---|---|---|
| POST | `/api/landlord/verification` | LANDLORD | Send documents: `{idDocumentUrl, ownershipDocumentUrl?, notes?}` (https links). One pending request at a time |
| GET | `/api/landlord/verification` | LANDLORD | My latest request and its outcome (404 if none yet) |
| GET | `/api/admin/landlords?status=PENDING` | ADMIN | Verification requests by status |
| POST | `/api/admin/landlords/{uid}/verify` | ADMIN | Approve (the landlord can now submit listings) |
| POST | `/api/admin/landlords/{uid}/reject` | ADMIN | Reject, body `{"reason": "..."}`; the landlord may apply again |

A landlord **must be VERIFIED before submitting a listing for approval** (403 otherwise).

## Moderation and reports (Phase 4B)
| Method | Path | Who | Description |
|---|---|---|---|
| POST | `/api/admin/listings/{id}/suspend` | ADMIN | APPROVED -> SUSPENDED, body `{"reason": "..."}`; disappears from search and nearby |
| POST | `/api/admin/listings/{id}/reinstate` | ADMIN | SUSPENDED -> APPROVED |
| POST | `/api/admin/reviews/{id}/hide`, `/restore` | ADMIN | Hide / restore a review (the listing's rating is recomputed exactly). `{id}` is the review id = its reservation id |
| POST | `/api/reports` | STUDENT, LANDLORD | Report a listing or review: `{targetType: LISTING/REVIEW, targetId, reason, details?}`. Not your own; one open report per target |
| GET | `/api/reports/mine` | STUDENT, LANDLORD | My reports (reporter details hidden) |
| GET | `/api/admin/reports?status=OPEN` | ADMIN | Report queue with reporter and a short description of the target |
| POST | `/api/admin/reports/{id}/resolve` | ADMIN | `{action: DISMISS / HIDE_REVIEW / SUSPEND_LISTING, note?}`. The action must match the target type |

## User management and monitoring (Phase 4B)
| Method | Path | Who | Description |
|---|---|---|---|
| GET | `/api/admin/users?role=&status=&q=` | ADMIN | Users (up to 500), filter by role, status, name/email text |
| GET | `/api/admin/users/{uid}` | ADMIN | One user |
| POST | `/api/admin/users/{uid}/suspend`, `/deactivate` | ADMIN | Body `{"reason": "..."}`. Takes effect immediately (see below). Admins cannot be suspended |
| POST | `/api/admin/users/{uid}/reactivate` | ADMIN | Back to ACTIVE |
| GET | `/api/admin/dashboard` | ADMIN | Counts: users by role/status, listings, reservations, reports, reviews, pending verifications |
| GET | `/api/admin/reservations?status=&limit=` | ADMIN | Newest reservations across all listings (max 200) |

### How suspension works
The account is added to an in-memory block list that every request checks, so even a login token that is still valid stops working at once (403). The Firebase login is also disabled and its refresh tokens revoked, so the user cannot sign in again. The block list is rebuilt from the database at startup. Limit: this assumes one running backend instance.

## Demo tools (development profile only; these endpoints do not exist in production)
| Method | Path | Who | Description |
|---|---|---|---|
| GET | `/api/dev/demo-accounts` | public | The demo accounts for the login selector: `[{label, email, password, role}]` |
| POST | `/api/dev/login` | public | Get a token for testing without an app |
| POST | `/api/admin/dev/reset-demo` | ADMIN | Delete and recreate the demo data (about a minute). Returns counts |

## Notes
- A room with pending or approved reservations cannot be deleted, and `availableSlots + approved reservations` cannot exceed `totalSlots` when a landlord edits a room.
- Distance is a straight-line estimate; travel time assumes roads ~30% longer and 20 km/h. A road-distance provider (OpenRouteService) can be plugged in later.
- Editing an APPROVED listing keeps it approved (administrators moderate through reports in Phase 4).
