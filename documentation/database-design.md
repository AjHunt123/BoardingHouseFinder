# Data Model (Firestore, `(default)` database)

Firestore has collections of documents instead of tables. Data that is read together is stored
together, and rules a SQL database would enforce are enforced in the backend services.

| Collection | Document ID | Main fields |
|---|---|---|
| `users` | Firebase Auth uid | email, fullName, contactNumber, role (STUDENT/LANDLORD/ADMIN), accountStatus (ACTIVE/SUSPENDED/DEACTIVATED), statusNote (why), landlordVerificationStatus |
| `landlordVerifications` | auto | landlordId, landlordName, landlordEmail, idDocumentUrl, ownershipDocumentUrl, notes, status (PENDING/VERIFIED/REJECTED), remarks, reviewedBy, reviewedAt |
| `campuses` | slug (`uc-main`, `uc-banilad`) or auto | name, address, latitude, longitude |
| `amenities` | slug (e.g. `wifi`) | name, icon |
| `boardingHouses` | auto | landlordId, name, description, addressLine, city, latitude, longitude, houseRules, status, photos[], amenityIds[], rooms[] (each: id, roomType, label, monthlyPrice, totalSlots, availableSlots), geofenceRadiusM (default 300), demo, avgRating, reviewCount, minPrice, totalAvailableSlots |
| `reservations` | auto | studentId, studentName, studentContactNumber, landlordId, boardingHouseId, boardingHouseName, roomId, roomLabel, monthlyPrice (at request time), status, moveInDate, message, decisionNote, decidedAt |
| `activeReservations` | `{studentId}_{roomId}` | reservationId. A lock document: exists only while that student has a PENDING/APPROVED reservation for that room |
| `reviews` | reservation ID | reservationId, studentId, studentName, boardingHouseId, rating 1-5, reviewText, status (VISIBLE/HIDDEN) |
| `users/{uid}/saved` | boardingHouseId | savedAt (also used for compare-up-to-3) |
| `users/{uid}/notifications` | auto | type, title, message, referenceId, read, createdAt |
| `reports` | auto | reporterId, reporterName, targetType (LISTING/REVIEW), targetId, targetLabel, reason, details, status (OPEN/RESOLVED/DISMISSED), resolutionNote, handledBy, resolvedAt |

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

Phase 4A design notes:
- **Atomic changes:** approving, cancelling, completing, requesting and reviewing each run as ONE Firestore transaction (reads first, then writes). Approving checks that a slot is free and takes it in the same transaction, so two approvals cannot both take the last slot. If another request changes the same data meanwhile, Firestore re-runs the work.
- **No duplicate requests:** the `activeReservations` lock document is created together with the reservation and removed when it is declined, cancelled or completed. Two simultaneous requests from the same student for the same room cannot both succeed.
- **One review per stay:** the review document ID equals the reservation ID. The listing's `avgRating` and `reviewCount` are updated in the same transaction.
- Roles of data: reservations store a copy of the room label, price and listing name so history stays readable if the landlord later edits the listing.

Phase 4B design notes:
- `boardingHouses` also stores `ratingSum`, so the average rating can be recomputed exactly when a review is hidden or restored (older documents without it are converted on read).
- `rejectionReason` on a listing also holds the reason for a suspension.
- Suspended or deactivated users are kept in `users` with their `accountStatus` and `statusNote`; nothing is deleted.
- Dashboard counts read only one field per document, which keeps Firestore reads low.
