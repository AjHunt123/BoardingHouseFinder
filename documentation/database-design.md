# Data Model (Firestore, `(default)` database)

Firestore has collections of documents instead of tables. Data that is read together is stored
together, and rules a SQL database would enforce are enforced in the backend services.

| Collection | Document ID | Main fields |
|---|---|---|
| `users` | Firebase Auth uid | email, fullName, contactNumber, role (STUDENT/LANDLORD/ADMIN), accountStatus, student/landlord profile fields, landlordVerificationStatus |
| `landlordVerifications` | auto | landlordId, idDocumentUrl, ownershipDocumentUrl, status, remarks, reviewedBy |
| `campuses` | slug (`uc-main`, `uc-banilad`) or auto | name, address, latitude, longitude |
| `amenities` | slug (e.g. `wifi`) | name, icon |
| `boardingHouses` | auto | landlordId, name, description, addressLine, city, latitude, longitude, houseRules, status, photos[], amenityIds[], rooms[] (each: id, roomType, label, monthlyPrice, totalSlots, availableSlots), geofenceRadiusM (default 300), demo, avgRating, reviewCount, minPrice, totalAvailableSlots |
| `reservations` | auto | studentId, landlordId, boardingHouseId, roomId, status, moveInDate, message, decisionNote |
| `reviews` | reservation ID | studentId, boardingHouseId, rating 1-5, reviewText, status (VISIBLE/HIDDEN) |
| `users/{uid}/saved` | boardingHouseId | savedAt (also used for compare-up-to-3) |
| `users/{uid}/notifications` | auto | type, title, message, referenceId, read, createdAt |
| `reports` | auto | reporterId, targetType (LISTING/REVIEW), targetId, reason, status, handledBy |

Rules enforced in services/transactions: slots never go below 0 or above total; one pending request
per student and room; reviews only for APPROVED/COMPLETED reservations; at least 3 photos before a
listing can be submitted; listings visible to students only when status is APPROVED.
Reservation statuses: PENDING, APPROVED, DECLINED, CANCELLED, COMPLETED.
Listing statuses: DRAFT, PENDING, APPROVED, REJECTED, SUSPENDED, ARCHIVED.
Free-tier note: Firestore gives 50,000 reads and 20,000 writes per day, so the backend caches
approved listings briefly.

Phase 3 design notes:
- Rooms live **inside** the listing document, so one read gives the whole listing and a reservation can change a room's slots and the listing totals in one atomic transaction (Phase 4).
- Distance and travel time to a campus are computed on the fly from coordinates (cheap, no storage). A stored cache will be added when OpenRouteService road distances are switched on.
- `minPrice` and `totalAvailableSlots` are recalculated by the backend whenever rooms change.
- Approved listings are cached in memory for up to 5 minutes and the cache is cleared on every listing write, to stay far below the free read limit.
