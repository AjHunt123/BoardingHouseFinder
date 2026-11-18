 #!/usr/bin/env bash
# Phase 4B automatic checks: landlord verification, listing suspension, reports and review moderation,
# user suspension (blocks a logged-in user immediately), dashboard and reservation monitoring.
# Start the backend first, then in a SECOND terminal:   bash scripts/test-phase4b.sh
# Each run creates 6 test accounts and 2 test listings (archived at the end).

BASE="${BASE:-http://localhost:8080}"
PASS=0; FAIL=0
STAMP=$(date +%s)
BODY=/tmp/bhf_body4b.txt
JSON='Content-Type: application/json'

status() { curl -s -o "$BODY" -w "%{http_code}" "$@"; }
has()    { grep -qF -- "$1" "$BODY" && echo yes || echo no; }
check()  { # check <name> <expected> <actual>
  if [ "$2" = "$3" ]; then echo "PASS  $1"; PASS=$((PASS+1));
  else echo "FAIL  $1  (expected $2, got $3)"; echo "        response: $(head -c 400 "$BODY")"; FAIL=$((FAIL+1)); fi
}
login() { curl -s -X POST "$BASE/api/dev/login" -H "$JSON" -d "{\"email\":\"$1\",\"password\":\"$2\"}" | sed -E 's/.*"idToken":"([^"]+)".*/\1/'; }
first_id() { grep -o '"id":"[^"]*"' "$BODY" | head -1 | cut -d'"' -f4; }
uid_of() { status "$BASE/api/users/me" -H "Authorization: Bearer $1" >/dev/null; grep -o '"uid":"[^"]*"' "$BODY" | head -1 | cut -d'"' -f4; }
listing_json() { echo "{\"name\":\"$1\",\"description\":\"Phase 4B tests\",\"addressLine\":\"Test St.\",\"city\":\"Cebu City\",\"latitude\":$2,\"longitude\":$3,\"amenityIds\":[\"wifi\"],\"photoUrls\":[\"https://example.com/1.jpg\",\"https://example.com/2.jpg\",\"https://example.com/3.jpg\"]}"; }
room_json() { echo '{"roomType":"SINGLE","label":"Single room","monthlyPrice":3500,"totalSlots":3}'; }
reserve_json() { echo "{\"listingId\":\"$1\",\"roomId\":\"$2\"}"; }

NAME="Moderation Test House $STAMP"
NAME_B="Landlord B House $STAMP"
echo "== Setting up (6 accounts) =="
reg() { status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d "{\"email\":\"$1_${STAMP}@example.com\",\"password\":\"Test1234\",\"fullName\":\"$2\",\"contactNumber\":\"09170000000\",\"role\":\"$3\"}" >/dev/null; }
reg landA "Lee Landlord" LANDLORD
reg landB "Lou Landlord" LANDLORD
reg s1 "Sam One" STUDENT
reg s2 "Sue Two" STUDENT
reg s3 "Sid Three" STUDENT
reg victim "Vic Tim" STUDENT
TLA=$(login "landA_${STAMP}@example.com" Test1234); TLB=$(login "landB_${STAMP}@example.com" Test1234)
T1=$(login "s1_${STAMP}@example.com" Test1234); T2=$(login "s2_${STAMP}@example.com" Test1234)
T3=$(login "s3_${STAMP}@example.com" Test1234); TV=$(login "victim_${STAMP}@example.com" Test1234)
TAD=$(login "admin@boardinghouse.com" "Demo123!")
for t in "$TLA" "$TLB" "$T1" "$T2" "$T3" "$TV" "$TAD"; do
  [ "${#t}" -gt 200 ] || { echo "Could not log in test accounts (is FIREBASE_WEB_API_KEY set for the backend?). Stopping."; exit 1; }
done
LA="Authorization: Bearer $TLA"; LB="Authorization: Bearer $TLB"; S1="Authorization: Bearer $T1"
S2="Authorization: Bearer $T2"; S3="Authorization: Bearer $T3"; SV="Authorization: Bearer $TV"; AD="Authorization: Bearer $TAD"
LAUID=$(uid_of "$TLA"); LBUID=$(uid_of "$TLB"); S1UID=$(uid_of "$T1"); VUID=$(uid_of "$TV"); ADMINUID=$(uid_of "$TAD")

echo; echo "== Landlord verification =="
status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LB" -d "$(listing_json "$NAME_B" 10.3395 123.9125)" >/dev/null; LBID=$(first_id)
status -X POST "$BASE/api/landlord/listings/$LBID/rooms" -H "$JSON" -H "$LB" -d "$(room_json)" >/dev/null
check "Unverified landlord cannot submit a listing" 403 "$(status -X POST "$BASE/api/landlord/listings/$LBID/submit" -H "$LB")"
check "Student cannot send verification"       403 "$(status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$S1" -d '{"idDocumentUrl":"https://example.com/id.jpg"}')"
check "No request yet -> 404"                  404 "$(status "$BASE/api/landlord/verification" -H "$LB")"
check "Verification needs an https link"       400 "$(status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$LB" -d '{"idDocumentUrl":"http://example.com/id.jpg"}')"
check "Verification needs the ID document"     400 "$(status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$LB" -d '{}')"
check "Landlord sends verification documents"  201 "$(status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$LB" -d '{"idDocumentUrl":"https://example.com/id.jpg","ownershipDocumentUrl":"https://example.com/title.jpg","notes":"Please check"}')"
check "Request is PENDING"                     yes "$(has '"status":"PENDING"')"
check "A second request while pending fails"   409 "$(status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$LB" -d '{"idDocumentUrl":"https://example.com/id2.jpg"}')"
check "Landlord reads own request"             200 "$(status "$BASE/api/landlord/verification" -H "$LB")"
check "Student cannot list requests"           403 "$(status "$BASE/api/admin/landlords" -H "$S1")"
check "Landlord cannot list requests"          403 "$(status "$BASE/api/admin/landlords" -H "$LA")"
check "Admin lists pending requests"           200 "$(status "$BASE/api/admin/landlords?status=PENDING" -H "$AD")"
check "List contains the landlord's email"     yes "$(has "landb_${STAMP}@example.com")"
check "Reject needs a reason"                  400 "$(status -X POST "$BASE/api/admin/landlords/$LBUID/reject" -H "$JSON" -H "$AD" -d '{"reason":""}')"
check "Admin rejects the request"              200 "$(status -X POST "$BASE/api/admin/landlords/$LBUID/reject" -H "$JSON" -H "$AD" -d '{"reason":"Photo is blurry"}')"
check "Request is REJECTED"                    yes "$(has '"status":"REJECTED"')"
check "Landlord sees the reason"               yes "$(status "$BASE/api/landlord/verification" -H "$LB" >/dev/null; has 'Photo is blurry')"
check "Landlord was notified of the result"    yes "$(status "$BASE/api/notifications" -H "$LB" >/dev/null; has 'LANDLORD_VERIFICATION_RESULT')"
check "Rejected landlord still cannot submit"  403 "$(status -X POST "$BASE/api/landlord/listings/$LBID/submit" -H "$LB")"
check "Rejected landlord can apply again"      201 "$(status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$LB" -d '{"idDocumentUrl":"https://example.com/id-clear.jpg"}')"
check "Verify an unknown landlord -> 404"      404 "$(status -X POST "$BASE/api/admin/landlords/nope/verify" -H "$AD")"
check "Verify a student -> 404"                404 "$(status -X POST "$BASE/api/admin/landlords/$S1UID/verify" -H "$AD")"
check "Student cannot verify"                  403 "$(status -X POST "$BASE/api/admin/landlords/$LBUID/verify" -H "$S1")"
check "Admin verifies the landlord"            200 "$(status -X POST "$BASE/api/admin/landlords/$LBUID/verify" -H "$AD")"
check "Request is VERIFIED"                    yes "$(has '"status":"VERIFIED"')"
check "Verifying again (nothing pending)"      409 "$(status -X POST "$BASE/api/admin/landlords/$LBUID/verify" -H "$AD")"
check "A verified landlord cannot re-apply"    409 "$(status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$LB" -d '{"idDocumentUrl":"https://example.com/again.jpg"}')"
check "Verified landlord can now submit"       200 "$(status -X POST "$BASE/api/landlord/listings/$LBID/submit" -H "$LB")"

# --- main test listing owned by landlord A (verified through the admin API) ---
status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "$LA" -d '{"idDocumentUrl":"https://example.com/id.jpg"}' >/dev/null
status -X POST "$BASE/api/admin/landlords/$LAUID/verify" -H "$AD" >/dev/null
status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" -d "$(listing_json "$NAME" 10.3395 123.9125)" >/dev/null; LID=$(first_id)
status -X POST "$BASE/api/landlord/listings/$LID/rooms" -H "$JSON" -H "$LA" -d "$(room_json)" >/dev/null
RID=$(grep -o '"rooms":\[{"id":"[^"]*"' "$BODY" | head -1 | sed -E 's/.*"id":"//; s/"$//')
status -X POST "$BASE/api/landlord/listings/$LID/submit" -H "$LA" >/dev/null
status -X POST "$BASE/api/admin/listings/$LID/approve" -H "$AD" >/dev/null
[ -n "$LID" ] && [ -n "$RID" ] || { echo "Setup failed (listing/room not created). Stopping."; exit 1; }

echo; echo "== Suspending and reinstating a listing =="
check "Student cannot suspend a listing"       403 "$(status -X POST "$BASE/api/admin/listings/$LID/suspend" -H "$JSON" -H "$S1" -d '{"reason":"x"}')"
check "Landlord cannot suspend a listing"      403 "$(status -X POST "$BASE/api/admin/listings/$LID/suspend" -H "$JSON" -H "$LA" -d '{"reason":"x"}')"
check "Suspending needs a reason"              400 "$(status -X POST "$BASE/api/admin/listings/$LID/suspend" -H "$JSON" -H "$AD" -d '{"reason":""}')"
check "Suspending an unknown listing -> 404"   404 "$(status -X POST "$BASE/api/admin/listings/nope/suspend" -H "$JSON" -H "$AD" -d '{"reason":"x"}')"
check "Admin suspends the listing"             200 "$(status -X POST "$BASE/api/admin/listings/$LID/suspend" -H "$JSON" -H "$AD" -d '{"reason":"Reported for fake photos"}')"
check "Listing is SUSPENDED"                   yes "$(has '"status":"SUSPENDED"')"
check "Suspended listing is hidden (detail)"   404 "$(status "$BASE/api/listings/$LID" -H "$S3")"
check "Suspended listing leaves search"        yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME" -H "$S3" >/dev/null; has '"totalItems":0')"
check "Suspended listing leaves nearby"        no  "$(status "$BASE/api/listings/nearby?latitude=10.3396&longitude=123.9126&radius=300" -H "$S3" >/dev/null; has "$NAME")"
check "Landlord is told about it"              yes "$(status "$BASE/api/notifications" -H "$LA" >/dev/null; has 'Listing suspended')"
check "Suspending twice is refused"            409 "$(status -X POST "$BASE/api/admin/listings/$LID/suspend" -H "$JSON" -H "$AD" -d '{"reason":"again"}')"
check "Suspended listing cannot be edited"     409 "$(status -X PUT "$BASE/api/landlord/listings/$LID" -H "$JSON" -H "$LA" -d "$(listing_json "$NAME" 10.3395 123.9125)")"
check "Admin reinstates the listing"           200 "$(status -X POST "$BASE/api/admin/listings/$LID/reinstate" -H "$AD")"
check "Listing is APPROVED again"              yes "$(has '"status":"APPROVED"')"
check "Reinstating twice is refused"           409 "$(status -X POST "$BASE/api/admin/listings/$LID/reinstate" -H "$AD")"
check "Visible to students again"              200 "$(status "$BASE/api/listings/$LID" -H "$S3")"

echo; echo "== Setting up two reviews =="
check "Student 1 reserves"                     201 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S1" -d "$(reserve_json $LID $RID)")"; RES1=$(first_id)
check "Student 2 reserves"                     201 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "$(reserve_json $LID $RID)")"; RES2=$(first_id)
check "Landlord approves student 1"            200 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/approve" -H "$LA")"
check "Landlord approves student 2"            200 "$(status -X POST "$BASE/api/landlord/reservations/$RES2/approve" -H "$LA")"
check "Student 1 reviews (5 stars)"            201 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d "{\"reservationId\":\"$RES1\",\"rating\":5,\"reviewText\":\"Lovely place\"}")"
check "Student 2 reviews (1 star)"             201 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S2" -d "{\"reservationId\":\"$RES2\",\"rating\":1,\"reviewText\":\"Terrible, rude owner and dirty\"}")"
check "Listing average is 3.0 (2 reviews)"     yes "$(status "$BASE/api/listings/$LID" -H "$S3" >/dev/null; has '"avgRating":3.0')"

echo; echo "== Reports =="
check "Admin cannot file a report"             403 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$AD" -d "{\"targetType\":\"LISTING\",\"targetId\":\"$LID\",\"reason\":\"x\"}")"
check "Student reports the listing"            201 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S1" -d "{\"targetType\":\"LISTING\",\"targetId\":\"$LID\",\"reason\":\"Photos look fake\",\"details\":\"Not the real house\"}")"; REP1=$(first_id)
check "Report is OPEN"                         yes "$(has '"status":"OPEN"')"
check "Report shows the listing name"          yes "$(has "$NAME")"
check "Reporter does not see reporter fields"  no  "$(has 'reporterId')"
check "Duplicate open report is refused"       409 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S1" -d "{\"targetType\":\"LISTING\",\"targetId\":\"$LID\",\"reason\":\"again\"}")"
check "Landlord cannot report own listing"     400 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$LA" -d "{\"targetType\":\"LISTING\",\"targetId\":\"$LID\",\"reason\":\"x\"}")"
check "Student 3 reports the bad review"       201 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S3" -d "{\"targetType\":\"REVIEW\",\"targetId\":\"$RES2\",\"reason\":\"Offensive language\"}")"; REP2=$(first_id)
check "Student cannot report own review"       400 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S2" -d "{\"targetType\":\"REVIEW\",\"targetId\":\"$RES2\",\"reason\":\"x\"}")"
check "Report on unknown listing -> 404"       404 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S3" -d '{"targetType":"LISTING","targetId":"nope","reason":"x"}')"
check "Report on unknown review -> 404"        404 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S3" -d '{"targetType":"REVIEW","targetId":"nope","reason":"x"}')"
check "Bad target type is rejected"            400 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S3" -d "{\"targetType\":\"BOGUS\",\"targetId\":\"$LID\",\"reason\":\"x\"}")"
check "Missing reason is rejected"             400 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S3" -d "{\"targetType\":\"LISTING\",\"targetId\":\"$LID\"}")"
check "Reporter lists own reports"             200 "$(status "$BASE/api/reports/mine" -H "$S1")"
check "Own list contains the report"           yes "$(has 'Photos look fake')"
check "Student cannot see the admin queue"     403 "$(status "$BASE/api/admin/reports" -H "$S1")"
check "Admin sees open reports"                200 "$(status "$BASE/api/admin/reports?status=OPEN" -H "$AD")"
check "Queue shows the review snippet"         yes "$(has 'Terrible')"
check "Queue shows who reported"               yes "$(has 'reporterName')"
check "HIDE_REVIEW on a listing report fails"  400 "$(status -X POST "$BASE/api/admin/reports/$REP1/resolve" -H "$JSON" -H "$AD" -d '{"action":"HIDE_REVIEW"}')"
check "SUSPEND_LISTING on a review report fails" 400 "$(status -X POST "$BASE/api/admin/reports/$REP2/resolve" -H "$JSON" -H "$AD" -d '{"action":"SUSPEND_LISTING"}')"
check "Resolving needs an action"              400 "$(status -X POST "$BASE/api/admin/reports/$REP2/resolve" -H "$JSON" -H "$AD" -d '{}')"
check "Unknown report -> 404"                  404 "$(status -X POST "$BASE/api/admin/reports/nope/resolve" -H "$JSON" -H "$AD" -d '{"action":"DISMISS"}')"
check "Student cannot resolve"                 403 "$(status -X POST "$BASE/api/admin/reports/$REP2/resolve" -H "$JSON" -H "$S1" -d '{"action":"DISMISS"}')"
check "Admin hides the reported review"        200 "$(status -X POST "$BASE/api/admin/reports/$REP2/resolve" -H "$JSON" -H "$AD" -d '{"action":"HIDE_REVIEW","note":"Offensive"}')"
check "Report is RESOLVED"                     yes "$(has '"status":"RESOLVED"')"
check "Hidden review disappears"               no  "$(status "$BASE/api/listings/$LID/reviews" -H "$S3" >/dev/null; has 'Terrible')"
check "Rating ignores it (5.0, 1 review)"      yes "$(status "$BASE/api/listings/$LID" -H "$S3" >/dev/null; has '"avgRating":5.0')"
check "Review count is 1"                      yes "$(has '"reviewCount":1')"
check "Resolving twice is refused"             409 "$(status -X POST "$BASE/api/admin/reports/$REP2/resolve" -H "$JSON" -H "$AD" -d '{"action":"DISMISS"}')"
check "Resolved report leaves the open queue"  no  "$(status "$BASE/api/admin/reports?status=OPEN" -H "$AD" >/dev/null; has "$REP2")"
check "Admin restores the review"              204 "$(status -X POST "$BASE/api/admin/reviews/$RES2/restore" -H "$AD")"
check "Rating counts it again (3.0)"           yes "$(status "$BASE/api/listings/$LID" -H "$S3" >/dev/null; has '"avgRating":3.0')"
check "Review count is 2 again"                yes "$(has '"reviewCount":2')"
check "Restoring twice is refused"             409 "$(status -X POST "$BASE/api/admin/reviews/$RES2/restore" -H "$AD")"
check "Admin hides a review directly"          204 "$(status -X POST "$BASE/api/admin/reviews/$RES2/hide" -H "$AD")"
check "Hiding twice is refused"                409 "$(status -X POST "$BASE/api/admin/reviews/$RES2/hide" -H "$AD")"
check "Hiding an unknown review -> 404"        404 "$(status -X POST "$BASE/api/admin/reviews/nope/hide" -H "$AD")"
check "Student cannot hide reviews"            403 "$(status -X POST "$BASE/api/admin/reviews/$RES2/hide" -H "$S1")"
check "Admin restores it again"                204 "$(status -X POST "$BASE/api/admin/reviews/$RES2/restore" -H "$AD")"
check "Admin dismisses the listing report"     200 "$(status -X POST "$BASE/api/admin/reports/$REP1/resolve" -H "$JSON" -H "$AD" -d '{"action":"DISMISS","note":"Photos are fine"}')"
check "Report is DISMISSED"                    yes "$(has '"status":"DISMISSED"')"
check "Listing is still visible"               200 "$(status "$BASE/api/listings/$LID" -H "$S3")"
check "Student 2 reports the listing again"    201 "$(status -X POST "$BASE/api/reports" -H "$JSON" -H "$S2" -d "{\"targetType\":\"LISTING\",\"targetId\":\"$LID\",\"reason\":\"Scam\"}")"; REP3=$(first_id)
check "Admin suspends the listing via report"  200 "$(status -X POST "$BASE/api/admin/reports/$REP3/resolve" -H "$JSON" -H "$AD" -d '{"action":"SUSPEND_LISTING","note":"Confirmed scam"}')"
check "Listing is now hidden"                  404 "$(status "$BASE/api/listings/$LID" -H "$S3")"
check "Admin reinstates it"                    200 "$(status -X POST "$BASE/api/admin/listings/$LID/reinstate" -H "$AD")"

echo; echo "== User management =="
check "Student cannot list users"              403 "$(status "$BASE/api/admin/users" -H "$S1")"
check "Admin lists users"                      200 "$(status "$BASE/api/admin/users" -H "$AD")"
check "List contains the test student"         yes "$(has "victim_${STAMP}@example.com")"
check "Filter by role LANDLORD"                no  "$(status "$BASE/api/admin/users?role=LANDLORD" -H "$AD" >/dev/null; has "victim_${STAMP}@example.com")"
check "Search by name"                         yes "$(status -G "$BASE/api/admin/users" --data-urlencode "q=Vic Tim" -H "$AD" >/dev/null; has "victim_${STAMP}@example.com")"
check "Bad role filter is rejected"            400 "$(status "$BASE/api/admin/users?role=BOGUS" -H "$AD")"
check "Admin opens one user"                   200 "$(status "$BASE/api/admin/users/$VUID" -H "$AD")"
check "Unknown user -> 404"                    404 "$(status "$BASE/api/admin/users/nope" -H "$AD")"
check "Suspending needs a reason"              400 "$(status -X POST "$BASE/api/admin/users/$VUID/suspend" -H "$JSON" -H "$AD" -d '{"reason":""}')"
check "Student cannot suspend anyone"          403 "$(status -X POST "$BASE/api/admin/users/$VUID/suspend" -H "$JSON" -H "$S1" -d '{"reason":"x"}')"
check "An admin cannot be suspended"           403 "$(status -X POST "$BASE/api/admin/users/$ADMINUID/suspend" -H "$JSON" -H "$AD" -d '{"reason":"x"}')"
check "Victim can use the API before"          200 "$(status "$BASE/api/users/me" -H "$SV")"
check "Admin suspends the student"             200 "$(status -X POST "$BASE/api/admin/users/$VUID/suspend" -H "$JSON" -H "$AD" -d '{"reason":"Harassment"}')"
check "Account is SUSPENDED with the reason"   yes "$(has '"accountStatus":"SUSPENDED"')"
check "The reason is recorded"                 yes "$(has 'Harassment')"
check "Token stops working immediately"        403 "$(status "$BASE/api/users/me" -H "$SV")"
check "Blocked response explains why"          yes "$(has 'suspended')"
check "Suspended user cannot sign in again"    401 "$(status -X POST "$BASE/api/dev/login" -H "$JSON" -d "{\"email\":\"victim_${STAMP}@example.com\",\"password\":\"Test1234\"}")"
check "Suspending twice is refused"            409 "$(status -X POST "$BASE/api/admin/users/$VUID/suspend" -H "$JSON" -H "$AD" -d '{"reason":"again"}')"
check "Admin deactivates the account"          200 "$(status -X POST "$BASE/api/admin/users/$VUID/deactivate" -H "$JSON" -H "$AD" -d '{"reason":"Closed at request"}')"
check "Account is DEACTIVATED"                 yes "$(has '"accountStatus":"DEACTIVATED"')"
check "Suspended accounts can be filtered"     yes "$(status "$BASE/api/admin/users?status=DEACTIVATED" -H "$AD" >/dev/null; has "victim_${STAMP}@example.com")"
check "Student cannot reactivate"              403 "$(status -X POST "$BASE/api/admin/users/$VUID/reactivate" -H "$S1")"
check "Admin reactivates the account"          200 "$(status -X POST "$BASE/api/admin/users/$VUID/reactivate" -H "$AD")"
check "Account is ACTIVE again"                yes "$(has '"accountStatus":"ACTIVE"')"
check "Reactivating an active account fails"   409 "$(status -X POST "$BASE/api/admin/users/$VUID/reactivate" -H "$AD")"
TV2=$(login "victim_${STAMP}@example.com" Test1234)
check "User can sign in again"                 yes "$([ "${#TV2}" -gt 200 ] && echo yes || echo no)"
check "And use the API again"                  200 "$(status "$BASE/api/users/me" -H "Authorization: Bearer $TV2")"

echo; echo "== Dashboard and monitoring =="
check "Student cannot see the dashboard"       403 "$(status "$BASE/api/admin/dashboard" -H "$S1")"
check "Admin opens the dashboard"              200 "$(status "$BASE/api/admin/dashboard" -H "$AD")"
check "Dashboard has user counts by role"      yes "$(has '"usersByRole"')"
check "Dashboard has listing counts"           yes "$(has '"listingsByStatus"')"
check "Dashboard has report counts"            yes "$(has '"reportsByStatus"')"
check "Dashboard has review counts"            yes "$(has '"reviewsByStatus"')"
check "Dashboard counts pending verifications" yes "$(has '"pendingLandlordVerifications"')"
check "Admin monitors reservations"            200 "$(status "$BASE/api/admin/reservations" -H "$AD")"
check "Monitor shows the test listing"         yes "$(has "$NAME")"
check "Monitor filters by status"              200 "$(status "$BASE/api/admin/reservations?status=APPROVED&limit=10" -H "$AD")"
check "Bad status filter is rejected"          400 "$(status "$BASE/api/admin/reservations?status=BOGUS" -H "$AD")"
check "Student cannot monitor reservations"    403 "$(status "$BASE/api/admin/reservations" -H "$S1")"
check "Landlord cannot monitor reservations"   403 "$(status "$BASE/api/admin/reservations" -H "$LA")"

# tidy up
status -X POST "$BASE/api/landlord/listings/$LID/archive" -H "$LA" >/dev/null
status -X POST "$BASE/api/landlord/listings/$LBID/archive" -H "$LB" >/dev/null
echo; echo "RESULT: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
