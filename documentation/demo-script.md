# Demo script (about 15 minutes)

**Before:** start the backend (`cd backend && mvn spring-boot:run`), make port 8080 Public, run `POST /api/admin/dev/reset-demo` if the data was changed, start the web app (`cd web && npm run dev`), start the Android emulator. All demo passwords: `Demo123!`.

1. **Architecture (1 min)** - one Spring Boot API + Firebase; web and Android are two clients; no client touches the database.
2. **Student on web (3 min)** - `student1@gmail.com`: search "Banilad", filter price, sort by distance, open a listing (map, geofence circle, reviews), save two, compare, reserve with a move-in date.
3. **Landlord on web (2 min)** - `landlord1@gmail.com`: dashboard stats, approve the pending reservation (overbooking protection: room count drops).
4. **Admin on web (2 min)** - `admin@boardinghouse.com`: approve the listing waiting in `landlord3`'s account, verify `landlord5`, resolve a report, suspend/reinstate a user.
5. **Android student (3 min)** - pick `student1` from the demo selector, browse, map tab, reserve, cancel.
6. **Proximity alert (2 min)** - Account > Nearby alerts ON, grant location "Allow all the time", set emulator location (Extended Controls > Location) near a saved boarding house -> notification; tap it -> opens the listing. Show the list of nearby houses.
7. **Android landlord/admin (1 min)** - create a listing by tapping the map; admin approves from the phone.
8. **Close (1 min)** - open `documentation/security.md` and `proposal-changes.md`; mention limitations.

**If something fails:** "Something went wrong" on Android = backend stopped or port 8080 became Private. Restart backend and set Public again.
