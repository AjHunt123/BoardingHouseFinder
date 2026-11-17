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

## Notes
- Distance is a straight-line estimate; travel time assumes roads ~30% longer and 20 km/h. A road-distance provider (OpenRouteService) can be plugged in later.
- Landlord verification, reports, suspension and token revocation arrive in Phase 4. Until then any landlord can submit listings.
- Editing an APPROVED listing keeps it approved (administrators moderate through reports in Phase 4).
