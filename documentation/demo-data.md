# Demo data (development only)

**Everything below is FICTIONAL demonstration data.** It is created by the `dev` profile only and is meant for
development and academic demonstrations. Never use it, or its shared password, in production.

Listing positions are measured offsets from real landmarks (UC Main 10.29692, 123.89693; UC Banilad 10.33833,
123.91194; Cebu City Hall 10.29286, 123.90136; Mandaue City Hall 10.32747, 123.94310). They are approximate map
points, not real properties, and every listing name ends with "(Demo)".

## Listings
| # | Name | Owner | Status | Where (fictional) | Free slots | What it demonstrates |
|---|---|---|---|---|---|---|
| 1 | Sunrise Boarding House | landlord1 | APPROVED | ~150 m from UC Banilad | 3 | Lowest price 3,500; rating 4.5 (2 reviews); the nearby-alert example |
| 2 | Banilad Scholars' Lodge | landlord1 | APPROVED | ~290 m from UC Banilad | 11 | Declined and cancelled reservations |
| 3 | Cuenco Study Nook | landlord2 | APPROVED | ~370 m from UC Banilad | **0** | Fully booked: never triggers a nearby alert |
| 4 | Kasambagan Budget Rooms | landlord2 | APPROVED | ~800 m from UC Banilad | 5 | A pending request |
| 5 | Sanciangko Student Dorm | landlord3 | APPROVED | ~170 m from UC Main | 11 | UC Main area, a review |
| 6 | Jakosalem Heritage Rooms | landlord3 | **PENDING** | near Cebu City Hall | 10 | Admin approval queue |
| 7 | Briones Budget Bedspace | landlord4 | APPROVED | near Cebu City Hall | 10 | A completed stay with a review |
| 8 | Mandaue Centro Residences | landlord4 | APPROVED | near Mandaue City Hall | 6 | Mandaue City listing |
| 9 | Mandaue Plaza Boarders' Inn | landlord5 | DRAFT | Brgy. Centro, Mandaue | 8 | Landlord who is not verified yet |
| 10 | Centro Family Boarding | landlord5 | DRAFT | Brgy. Centro, Mandaue | 3 | Same |

Each listing has 3 placeholder photos from picsum.photos, amenities, house rules, room types with different
prices, and a geofence radius of 300 m. Landlord 5's verification request is PENDING so an administrator can
verify the landlord, after which the landlord can submit those drafts and an administrator can approve them.

## Consistency rules the seeder enforces
- Free slots = total slots minus APPROVED reservations of that room (the seeder refuses to overbook).
- A student has at most one PENDING/APPROVED reservation per room (the same lock the live API uses).
- Reviews exist only for APPROVED or COMPLETED reservations, one per reservation; each listing's average rating
  is computed from them.
- Saved listings point only to APPROVED listings.
- Notifications cover every type: new request, approved, declined, cancelled, landlord verification, listing approval.
- Reservations in all statuses: 6 APPROVED, 5 PENDING, 1 DECLINED, 1 CANCELLED, 1 COMPLETED.

## Idempotent and resettable
The seeder writes a marker (`meta/demoSeed`). If it exists, a restart does nothing. `POST /api/admin/dev/reset-demo`
(admin only, dev only) deletes the demo accounts and everything attached to them or to the demo listings, then
creates the data again. Accounts and data from test scripts are not touched.
