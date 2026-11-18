#!/usr/bin/env bash
# Phase 4A automatic checks: reservations (incl. overbooking and double-click protection),
# notifications, reviews and ratings, saved listings, compare, landlord statistics.
# Start the backend first, then in a SECOND terminal:   bash scripts/test-phase4a.sh
# Each run creates 5 test accounts and 1 test listing (archived at the end).

BASE="${BASE:-http://localhost:8080}"
PASS=0; FAIL=0
STAMP=$(date +%s)
BODY=/tmp/bhf_body4.txt
JSON='Content-Type: application/json'

status() { curl -s -o "$BODY" -w "%{http_code}" "$@"; }
has()    { grep -qF -- "$1" "$BODY" && echo yes || echo no; }
check()  { # check <name> <expected> <actual>
  if [ "$2" = "$3" ]; then echo "PASS  $1"; PASS=$((PASS+1));
  else echo "FAIL  $1  (expected $2, got $3)"; echo "        response: $(head -c 400 "$BODY")"; FAIL=$((FAIL+1)); fi
}
login() { curl -s -X POST "$BASE/api/dev/login" -H "$JSON" -d "{\"email\":\"$1\",\"password\":\"$2\"}" | sed -E 's/.*"idToken":"([^"]+)".*/\1/'; }
first_id() { grep -o '"id":"[^"]*"' "$BODY" | head -1 | cut -d'"' -f4; }
room_id_n() { grep -o '"id":"[^"]*","roomType"' "$BODY" | sed -E 's/"id":"([^"]*)".*/\1/' | sed -n "${1}p"; }
reserve_json() { echo "{\"listingId\":\"$1\",\"roomId\":\"$2\"$3}"; }
room_json() { echo "{\"roomType\":\"$1\",\"label\":\"$2\",\"monthlyPrice\":$3,\"totalSlots\":$4}"; }

NAME="Reservation Test House $STAMP"
echo "== Setting up (5 accounts, 1 approved listing with 3 rooms) =="
reg() { status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d "{\"email\":\"$1_${STAMP}@example.com\",\"password\":\"Test1234\",\"fullName\":\"$2\",\"contactNumber\":\"$4\",\"role\":\"$3\"}" >/dev/null; }
reg landA "Lee Landlord" LANDLORD 09170000001
reg landB "Lou Landlord" LANDLORD 09170000002
reg s1 "Sam One" STUDENT 09171234567
reg s2 "Sue Two" STUDENT 09170000003
reg s3 "Sid Three" STUDENT 09170000004
TLA=$(login "landA_${STAMP}@example.com" Test1234); TLB=$(login "landB_${STAMP}@example.com" Test1234)
T1=$(login "s1_${STAMP}@example.com" Test1234); T2=$(login "s2_${STAMP}@example.com" Test1234); T3=$(login "s3_${STAMP}@example.com" Test1234)
TAD=$(login "admin@boardinghouse.com" "Demo123!")
for t in "$TLA" "$TLB" "$T1" "$T2" "$T3" "$TAD"; do
  [ "${#t}" -gt 200 ] || { echo "Could not log in test accounts (is FIREBASE_WEB_API_KEY set for the backend?). Stopping."; exit 1; }
done
LA="Authorization: Bearer $TLA"; LB="Authorization: Bearer $TLB"; S1="Authorization: Bearer $T1"
S2="Authorization: Bearer $T2"; S3="Authorization: Bearer $T3"; AD="Authorization: Bearer $TAD"

# A landlord must be VERIFIED before submitting listings: send documents, then the admin verifies.
verify_landlord() { # $1 = landlord token
  status "$BASE/api/users/me" -H "Authorization: Bearer $1" >/dev/null
  local uid; uid=$(grep -o '"uid":"[^"]*"' "$BODY" | head -1 | cut -d'"' -f4)
  status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "Authorization: Bearer $1" \
    -d '{"idDocumentUrl":"https://example.com/id.jpg","ownershipDocumentUrl":"https://example.com/title.jpg"}' >/dev/null
  status -X POST "$BASE/api/admin/landlords/$uid/verify" -H "$AD" >/dev/null
}
verify_landlord "$TLA"

status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" -d "{\"name\":\"$NAME\",\"description\":\"Reservation tests\",\"addressLine\":\"Test St.\",\"city\":\"Cebu City\",\"latitude\":10.3395,\"longitude\":123.9125,\"amenityIds\":[\"wifi\"],\"photoUrls\":[\"https://example.com/1.jpg\",\"https://example.com/2.jpg\",\"https://example.com/3.jpg\"]}" >/dev/null
LID=$(first_id)
status -X POST "$BASE/api/landlord/listings/$LID/rooms" -H "$JSON" -H "$LA" -d "$(room_json SINGLE "Single room" 3500 2)" >/dev/null; R1=$(room_id_n 1)
status -X POST "$BASE/api/landlord/listings/$LID/rooms" -H "$JSON" -H "$LA" -d "$(room_json DOUBLE "Double room" 2500 1)" >/dev/null; R2=$(room_id_n 2)
status -X POST "$BASE/api/landlord/listings/$LID/rooms" -H "$JSON" -H "$LA" -d "$(room_json SHARED "Shared room" 1500 5)" >/dev/null; R3=$(room_id_n 3)
status -X POST "$BASE/api/landlord/listings/$LID/submit" -H "$LA" >/dev/null
[ -n "$LID" ] && [ -n "$R1" ] && [ -n "$R2" ] && [ -n "$R3" ] || { echo "Setup failed (listing/rooms not created). Stopping."; exit 1; }
check "Admin approves the test listing"        200 "$(status -X POST "$BASE/api/admin/listings/$LID/approve" -H "$AD")"
check "Landlord is told the listing was approved" yes "$(status "$BASE/api/notifications" -H "$LA" >/dev/null; has 'LISTING_APPROVAL_RESULT')"

echo; echo "== Requesting a reservation =="
check "Landlord cannot request"                403 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$LA" -d "$(reserve_json $LID $R1)")"
check "Admin cannot request"                   403 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$AD" -d "$(reserve_json $LID $R1)")"
check "No token -> 401"                        401 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -d "$(reserve_json $LID $R1)")"
check "Student requests the single room"       201 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S1" -d "$(reserve_json $LID $R1 ',"moveInDate":"2099-01-15","message":"Hello!"')")"
RES1=$(first_id)
check "New request is PENDING"                 yes "$(has '"status":"PENDING"')"
check "Request keeps the price at that time"   yes "$(has '"monthlyPrice":3500.0')"
check "Same room twice is rejected"            409 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S1" -d "$(reserve_json $LID $R1)")"
check "Unknown room is rejected"               404 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "$(reserve_json $LID nope)")"
check "Unknown listing is rejected"            404 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "$(reserve_json nope $R1)")"
check "Move-in date in the past is rejected"   400 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "$(reserve_json $LID $R1 ',"moveInDate":"2020-01-01"')")"
check "Missing roomId is rejected"             400 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "{\"listingId\":\"$LID\"}")"
check "Student sees own reservations"          200 "$(status "$BASE/api/reservations/mine" -H "$S1")"
check "My reservations show the listing name"  yes "$(has "$NAME")"
check "Another student sees none of them"      yes "$(status "$BASE/api/reservations/mine" -H "$S2" >/dev/null; has '[]')"
check "Student cannot use landlord area"       403 "$(status "$BASE/api/landlord/reservations" -H "$S1")"

echo; echo "== Notifications =="
check "Landlord has a new-request notification" yes "$(status "$BASE/api/notifications" -H "$LA" >/dev/null; has 'NEW_RESERVATION_REQUEST')"
check "Landlord unread count is above zero"    no  "$(status "$BASE/api/notifications/unread-count" -H "$LA" >/dev/null; has '"unread":0')"
check "Notifications need a token"             401 "$(status "$BASE/api/notifications")"

echo; echo "== Landlord decisions =="
check "Other landlord sees no reservations"    no  "$(status "$BASE/api/landlord/reservations" -H "$LB" >/dev/null; has "$NAME")"
check "Other landlord cannot approve"          404 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/approve" -H "$LB")"
check "Student cannot approve (other)"         403 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/approve" -H "$S2")"
check "Student cannot approve (own)"           403 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/approve" -H "$S1")"
check "Landlord lists pending requests"        200 "$(status "$BASE/api/landlord/reservations?status=PENDING" -H "$LA")"
check "Landlord sees the student's name"       yes "$(has 'Sam One')"
check "Contact hidden while pending"           no  "$(has 'studentContactNumber')"
check "Bad status filter is rejected"          400 "$(status "$BASE/api/landlord/reservations?status=BOGUS" -H "$LA")"
check "Landlord approves"                      200 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/approve" -H "$LA")"
check "Reservation is APPROVED"                yes "$(has '"status":"APPROVED"')"
check "Approving takes a slot (8 -> 7)"        yes "$(status "$BASE/api/listings/$LID" -H "$S3" >/dev/null; has '"totalAvailableSlots":7')"
check "Approving twice is rejected"            409 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/approve" -H "$LA")"
check "Student is told it was approved"        yes "$(status "$BASE/api/notifications" -H "$S1" >/dev/null; has 'RESERVATION_APPROVED')"
check "Contact shared once approved"           yes "$(status "$BASE/api/landlord/reservations?status=APPROVED" -H "$LA" >/dev/null; has '09171234567')"

echo; echo "== Overbooking protection (double room has ONE slot) =="
check "Student 1 requests the double room"     201 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S1" -d "$(reserve_json $LID $R2)")"
RES2=$(first_id)
check "Student 2 requests the same room"       201 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "$(reserve_json $LID $R2)")"
RES3=$(first_id)
check "Landlord approves student 1"            200 "$(status -X POST "$BASE/api/landlord/reservations/$RES2/approve" -H "$LA")"
check "Second approval is blocked (full)"      409 "$(status -X POST "$BASE/api/landlord/reservations/$RES3/approve" -H "$LA")"
check "Full room refuses new requests"         409 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S3" -d "$(reserve_json $LID $R2)")"
check "Student 2 cannot cancel student 1's"    404 "$(status -X POST "$BASE/api/reservations/$RES2/cancel" -H "$S2")"
check "Student 1 cancels the approved one"     200 "$(status -X POST "$BASE/api/reservations/$RES2/cancel" -H "$S1")"
check "Cancelled reservation is CANCELLED"     yes "$(has '"status":"CANCELLED"')"
check "Cancelling twice is rejected"           409 "$(status -X POST "$BASE/api/reservations/$RES2/cancel" -H "$S1")"
check "Landlord is told about the cancellation" yes "$(status "$BASE/api/notifications" -H "$LA" >/dev/null; has 'RESERVATION_CANCELLED')"
check "The freed slot lets student 2 in"       200 "$(status -X POST "$BASE/api/landlord/reservations/$RES3/approve" -H "$LA")"

echo; echo "== Decline, then ask again =="
check "Student 2 requests the single room"     201 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "$(reserve_json $LID $R1)")"
RES4=$(first_id)
check "Landlord declines with a note"          200 "$(status -X POST "$BASE/api/landlord/reservations/$RES4/decline" -H "$JSON" -H "$LA" -d '{"note":"Room reserved for a relative"}')"
check "Reservation is DECLINED with the note"  yes "$(has 'Room reserved for a relative')"
check "Declining twice is rejected"            409 "$(status -X POST "$BASE/api/landlord/reservations/$RES4/decline" -H "$LA")"
check "Student is told it was declined"        yes "$(status "$BASE/api/notifications" -H "$S2" >/dev/null; has 'RESERVATION_DECLINED')"
check "After a decline the student can ask again" 201 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S2" -d "$(reserve_json $LID $R1)")"
RES5=$(first_id)
check "Student cancels the pending request"    200 "$(status -X POST "$BASE/api/reservations/$RES5/cancel" -H "$S2")"

echo; echo "== Double-click protection (two requests at the same moment) =="
rm -f /tmp/bhf_c1 /tmp/bhf_c2
curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE/api/reservations" -H "$JSON" -H "$S3" -d "$(reserve_json $LID $R3)" > /tmp/bhf_c1 &
curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE/api/reservations" -H "$JSON" -H "$S3" -d "$(reserve_json $LID $R3)" > /tmp/bhf_c2 &
wait
BOTH=$(printf '%s\n' "$(cat /tmp/bhf_c1)" "$(cat /tmp/bhf_c2)" | sort | tr '\n' ' ')
check "Exactly one of two simultaneous requests wins" "201 409 " "$BOTH"

echo; echo "== Reviews and ratings =="
status "$BASE/api/reservations/mine" -H "$S3" >/dev/null; RES6=$(first_id)
check "Pending stay cannot be reviewed"        409 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S3" -d "{\"reservationId\":\"$RES6\",\"rating\":5}")"
check "Cancelled stay cannot be reviewed"      409 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d "{\"reservationId\":\"$RES2\",\"rating\":5}")"
check "Rating 6 is rejected"                   400 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d "{\"reservationId\":\"$RES1\",\"rating\":6}")"
check "Rating 0 is rejected"                   400 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d "{\"reservationId\":\"$RES1\",\"rating\":0}")"
check "Missing reservationId is rejected"      400 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d '{"rating":4}')"
check "Someone else's stay cannot be reviewed" 404 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S2" -d "{\"reservationId\":\"$RES1\",\"rating\":5}")"
check "Landlord cannot review"                 403 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$LA" -d "{\"reservationId\":\"$RES1\",\"rating\":5}")"
check "Student 1 reviews the approved stay"    201 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d "{\"reservationId\":\"$RES1\",\"rating\":5,\"reviewText\":\"Great place, very clean\"}")"
check "Review shows a shortened name"          yes "$(has '"authorName":"Sam O."')"
check "A second review of the same stay fails" 409 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d "{\"reservationId\":\"$RES1\",\"rating\":1}")"
check "Listing average is now 5.0 (1 review)"  yes "$(status "$BASE/api/listings/$LID" -H "$S3" >/dev/null; has '"avgRating":5.0')"
check "Listing review count is 1"              yes "$(has '"reviewCount":1')"
check "Student 2 reviews the approved stay"    201 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S2" -d "{\"reservationId\":\"$RES3\",\"rating\":3,\"reviewText\":\"Okay for the price\"}")"
check "Average is now 4.0 (2 reviews)"         yes "$(status "$BASE/api/listings/$LID" -H "$S3" >/dev/null; has '"avgRating":4.0')"
check "Review count is 2"                      yes "$(has '"reviewCount":2')"
check "Anyone logged in can read the reviews"  200 "$(status "$BASE/api/listings/$LID/reviews" -H "$S3")"
check "Reviews contain the text"               yes "$(has 'Great place, very clean')"
check "Reviews of unknown listing -> 404"      404 "$(status "$BASE/api/listings/nope/reviews" -H "$S3")"
check "minRating 4.5 excludes the listing"     yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME" -d minRating=4.5 -H "$S3" >/dev/null; has '"totalItems":0')"
check "minRating 4 includes the listing"       yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME" -d minRating=4 -H "$S3" >/dev/null; has '"totalItems":1')"

echo; echo "== Completing a stay =="
check "Completing a pending request is refused" 409 "$(status -X POST "$BASE/api/landlord/reservations/$RES6/complete" -H "$LA")"
check "Landlord completes the stay"            200 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/complete" -H "$LA")"
check "Reservation is COMPLETED"               yes "$(has '"status":"COMPLETED"')"
check "The slot is free again (6 -> 7)"        yes "$(status "$BASE/api/listings/$LID" -H "$S3" >/dev/null; has '"totalAvailableSlots":7')"
check "Completing twice is refused"            409 "$(status -X POST "$BASE/api/landlord/reservations/$RES1/complete" -H "$LA")"

echo; echo "== Saved listings and compare =="
check "Landlord cannot save listings"          403 "$(status -X PUT "$BASE/api/saved/$LID" -H "$LA")"
check "Student saves a listing"                204 "$(status -X PUT "$BASE/api/saved/$LID" -H "$S1")"
check "Saving twice is fine"                   204 "$(status -X PUT "$BASE/api/saved/$LID" -H "$S1")"
check "Saved list contains it"                 200 "$(status "$BASE/api/saved" -H "$S1")"
check "Saved list shows the name"              yes "$(has "$NAME")"
check "Saving an unknown listing fails"        404 "$(status -X PUT "$BASE/api/saved/nope" -H "$S1")"
check "Compare one listing"                    200 "$(status -G "$BASE/api/compare" -d "ids=$LID" -H "$S1")"
check "Compare more than 3 is rejected"        400 "$(status -G "$BASE/api/compare" -d "ids=$LID,b,c,d" -H "$S1")"
check "Compare with an unknown listing fails"  404 "$(status -G "$BASE/api/compare" -d "ids=$LID,nope" -H "$S1")"
check "Student removes it"                     204 "$(status -X DELETE "$BASE/api/saved/$LID" -H "$S1")"
check "Saved list is empty again"              yes "$(status "$BASE/api/saved" -H "$S1" >/dev/null; has '[]')"

echo; echo "== Reading notifications =="
status "$BASE/api/notifications" -H "$S1" >/dev/null; NID=$(first_id)
check "Mark one notification as read"          204 "$(status -X POST "$BASE/api/notifications/$NID/read" -H "$S1")"
check "Unknown notification -> 404"            404 "$(status -X POST "$BASE/api/notifications/nope/read" -H "$S1")"
check "Another user cannot read mine"          404 "$(status -X POST "$BASE/api/notifications/$NID/read" -H "$S2")"
check "Mark everything as read"                204 "$(status -X POST "$BASE/api/notifications/read-all" -H "$LA")"
check "Unread count is zero"                   yes "$(status "$BASE/api/notifications/unread-count" -H "$LA" >/dev/null; has '"unread":0')"

echo; echo "== Rooms with reservations are protected =="
check "Room with a pending request can't be deleted" 409 "$(status -X DELETE "$BASE/api/landlord/listings/$LID/rooms/$R3" -H "$LA")"
check "Cannot free slots that are approved"    400 "$(status -X PUT "$BASE/api/landlord/listings/$LID/rooms/$R2" -H "$JSON" -H "$LA" -d '{"roomType":"DOUBLE","label":"Double room","monthlyPrice":2500,"totalSlots":1,"availableSlots":1}')"
check "Room without active reservations can go" 200 "$(status -X DELETE "$BASE/api/landlord/listings/$LID/rooms/$R1" -H "$LA")"

echo; echo "== Landlord statistics =="
check "Landlord reads statistics"              200 "$(status "$BASE/api/landlord/stats" -H "$LA")"
check "Statistics include reservation counts"  yes "$(has '"reservationsByStatus"')"
check "Statistics count 2 reviews"             yes "$(has '"totalReviews":2')"
check "Student cannot read landlord statistics" 403 "$(status "$BASE/api/landlord/stats" -H "$S1")"

status -X POST "$BASE/api/landlord/listings/$LID/archive" -H "$LA" >/dev/null   # tidy up
echo; echo "RESULT: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
