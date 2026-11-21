# Test plan

## 1. Backend integration scripts (backend running)
| Script | Covers | Expected |
|---|---|---|
| `scripts/test-phase2.sh` | login, roles, 401/403 | 27 passed |
| `scripts/test-phase3.sh` | listings, search, filters, nearby | 82 passed |
| `scripts/test-phase4a.sh` | reservations, overbooking, reviews, saved, notifications | 101 passed |
| `scripts/test-phase4b.sh` | verification, moderation, suspension, reports | 139 passed |
| `scripts/test-phase5.sh` | demo data and reset | 153 passed |
`bash scripts/test-all.sh` runs all of them. The counts may differ slightly if scripts were extended; the rule is **0 failed**.
Unit test: `DocumentIdsTest` (readable Firestore ids sort by creation time) via `cd backend && mvn test`.

## 2. Web
`cd web && npm test` (22 files, 104 tests, fake API) and `npx tsc --noEmit`. Last run: all passed, no type errors.

## 3. Android manual checklist (emulator)
| # | Test | Expected |
|---|---|---|
| A1 | Open app, pick demo account on login | list appears from the API, login works |
| A2 | Student: search, filter, sort, open detail | results and distance match web |
| A3 | Student: reserve with date picker, cancel | status changes; landlord sees it |
| A4 | Student: save listing | appears in Saved |
| A5 | Landlord: new listing with 3 photos + room, submit | status PENDING |
| A6 | Admin: approve listing | listing visible to students |
| A7 | Map tab | pins from listings; tap opens detail |
| A8 | Wrong role access (e.g. student token to `/api/admin/users` via Swagger) | 403 |
| G1-G8 | `mobile/android/GEOFENCING_TESTS.md` | see that file (G1 enter, G2 no repeat, G3 outside, G4 full, G5 unapproved, G6 alerts off, G7 permission denied, G8 logout) |

Record results (pass/fail, date, tester) in the table at the end of `GEOFENCING_TESTS.md`.

## 4. Security checks
1. Call any `/api/**` endpoint without a token -> 401.
2. Student token on `/api/landlord/**` or `/api/admin/**` -> 403.
3. Landlord A requests landlord B's listing id -> 404.
4. Suspend a user in the admin page; their next request is refused.
5. `git ls-files | grep -E "local.properties|\.env|serviceAccount|adminsdk"` returns nothing except `web/.env.example`.
