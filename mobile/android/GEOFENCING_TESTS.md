# Proximity alerts (geofencing) – how it works and how to test

## How it works
- Student turns on **Account > Nearby alerts**. The app explains what it does, then asks for location (and notification) permission.
- The app reads the phone's position and asks the backend (`GET /api/listings/nearby`, students only) for **approved listings with free rooms** within 5 km. The backend does not store the position.
- For each result (max 50) the app registers an Android **geofence** (Google Play services Geofencing API) with the listing's own radius (default 300 m), **ENTER** transition only.
- When the phone enters a geofence, `GeofenceReceiver` re-checks the listing (still has free rooms?) and shows a notification. Tapping it opens the listing.
- **No repeats:** each listing notifies at most once per 24 hours.
- Turning the switch off, or logging out, removes all geofences and forgets the stored alert data.
- Only the student role gets this feature. Android removes geofences on reboot or when location is switched off; open the app (or tap Refresh) to register them again.

## Emulator tips
- Set the fake GPS: emulator toolbar **⋯ (Extended controls) > Location**, type latitude and longitude, press **Set location**.
- Order: set a start point, open **Account > Nearby alerts > Refresh**, then set a point inside a listing's radius and wait up to about a minute.
- Demo listing points (inside the radius): Sunrise Boarding House (Demo) 10.33950, 123.91260 · downtown listing 10.29400, 123.90000.
- A point outside every radius: 10.31500, 123.90000.
- Pull down the notification shade in the emulator to see notifications.

## The 8 test scenarios
| # | Scenario | Steps | Expected |
|---|----------|-------|----------|
| 1 | Enter a listing's radius | Alerts on, Refresh at 10.3150,123.9000, then set location to 10.33950,123.91260 | Notification "Sunrise Boarding House (Demo)" |
| 2 | No repeat | Right after 1, set another point inside the same radius, or move out and back in | No second notification within 24 h |
| 3 | Outside every radius | Set location to 10.31500,123.90000 | No notification |
| 4 | Listing is full | Fill every slot of a listing (reserve and approve) then go there | No notification (server excludes it) |
| 5 | Listing not approved | Landlord submits a new listing; do not approve it; go there | No notification |
| 6 | Alerts switched off | Turn the switch off, then go to a listing | No notification |
| 7 | Permission denied | Turn alerts on and tap Deny for location | Status says permission denied; alerts stay off; app keeps working |
| 8 | Logout | Log out, go to a listing | No notification; log in again, alerts are off |

## Results (fill in)
| # | Scenario | Pass / Fail | Date | Notes |
|---|---|---|---|---|
| 1 | Enter radius -> notification | Pass (confirmed) | | |
| 2 | No repeat notification | | | |
| 3 | Outside radius -> none | | | |
| 4 | Full listing -> none | | | |
| 5 | Unapproved listing -> none | | | |
| 6 | Alerts off -> none | | | |
| 7 | Permission denied -> clear message | | | |
| 8 | Logout -> fences removed | | | |
