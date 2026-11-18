#!/usr/bin/env bash
# Phase 5 automatic checks: the DEMO data (accounts, listings, reservations, reviews, saved listings,
# notifications), the demo login list, and the demo reset. Start the backend first (dev profile), then:
#     bash scripts/test-phase5.sh
# The last section RESETS the demo data (about a minute). Test accounts from other scripts are not touched.

BASE="${BASE:-http://localhost:8080}"
PASS=0; FAIL=0
BODY=/tmp/bhf_body5.txt
JSON='Content-Type: application/json'

status() { curl -s -o "$BODY" -w "%{http_code}" "$@"; }
has()    { grep -qF -- "$1" "$BODY" && echo yes || echo no; }
check()  { # check <name> <expected> <actual>
  if [ "$2" = "$3" ]; then echo "PASS  $1"; PASS=$((PASS+1));
  else echo "FAIL  $1  (expected $2, got $3)"; echo "        response: $(head -c 400 "$BODY")"; FAIL=$((FAIL+1)); fi
}
login() { curl -s -X POST "$BASE/api/dev/login" -H "$JSON" -d "{\"email\":\"$1\",\"password\":\"Demo123!\"}" | sed -E 's/.*"idToken":"([^"]+)".*/\1/'; }
is_token() { [ "${#1}" -gt 200 ] && echo yes || echo no; }
role_of() { grep -o '"role":"[A-Z]*"' "$BODY" | head -1 | cut -d'"' -f4; }
# number after a key, inside a named map of the last response, e.g. section_count listingsByStatus APPROVED
section_count() { sed -E "s/.*\"$1\":\{([^}]*)\}.*/\1/" "$BODY" | grep -o "\"$2\":[0-9]*" | head -1 | cut -d: -f2; }
at_least() { [ "${1:-0}" -ge "$2" ] && echo yes || echo no; }
total_items() { grep -o '"totalItems":[0-9]*' "$BODY" | head -1 | cut -d: -f2; }

declare -A TOK
ACCOUNTS="admin@boardinghouse.com:ADMIN admin2@boardinghouse.com:ADMIN landlord1@gmail.com:LANDLORD landlord2@gmail.com:LANDLORD landlord3@gmail.com:LANDLORD landlord4@gmail.com:LANDLORD landlord5@gmail.com:LANDLORD student1@gmail.com:STUDENT student2@gmail.com:STUDENT student3@gmail.com:STUDENT student4@gmail.com:STUDENT student5@gmail.com:STUDENT student6@gmail.com:STUDENT student7@gmail.com:STUDENT student8@gmail.com:STUDENT student9@gmail.com:STUDENT student10@gmail.com:STUDENT"

echo "== Demo login list (for the web login page selector) =="
check "List is available without logging in"      200 "$(status "$BASE/api/dev/demo-accounts")"
check "Contains the first admin"                  yes "$(has 'admin@boardinghouse.com')"
check "Contains the second admin"                 yes "$(has 'admin2@boardinghouse.com')"
check "Contains landlord 1 and landlord 5"        yes "$(has 'landlord1@gmail.com')"
check "Contains student 1 and student 10"         yes "$(has 'student10@gmail.com')"
check "Shows the demo password"                   yes "$(has 'Demo123!')"
check "Has readable labels"                       yes "$(has '"label":"Landlord Account 1"')"

echo; echo "== Every demo account can log in =="
for pair in $ACCOUNTS; do
  email="${pair%%:*}"; role="${pair##*:}"
  TOK[$email]=$(login "$email")
  check "$email gets a token" yes "$(is_token "${TOK[$email]}")"
  status "$BASE/api/users/me" -H "Authorization: Bearer ${TOK[$email]}" >/dev/null
  check "$email has role $role" "$role" "$(role_of)"
done
ADM="Authorization: Bearer ${TOK[admin@boardinghouse.com]}"
S1="Authorization: Bearer ${TOK[student1@gmail.com]}"; S3="Authorization: Bearer ${TOK[student3@gmail.com]}"
S4="Authorization: Bearer ${TOK[student4@gmail.com]}"; S5="Authorization: Bearer ${TOK[student5@gmail.com]}"
S7="Authorization: Bearer ${TOK[student7@gmail.com]}"
L1="Authorization: Bearer ${TOK[landlord1@gmail.com]}"; L2="Authorization: Bearer ${TOK[landlord2@gmail.com]}"
L3="Authorization: Bearer ${TOK[landlord3@gmail.com]}"; L5="Authorization: Bearer ${TOK[landlord5@gmail.com]}"

echo; echo "== The demo data exists (administrator dashboard) =="
check "Admin 2 can open the dashboard"            200 "$(status "$BASE/api/admin/dashboard" -H "Authorization: Bearer ${TOK[admin2@boardinghouse.com]}")"
check "Admin opens the dashboard"                 200 "$(status "$BASE/api/admin/dashboard" -H "$ADM")"
check "At least 10 students"                      yes "$(at_least "$(section_count usersByRole STUDENT)" 10)"
check "At least 5 landlords"                      yes "$(at_least "$(section_count usersByRole LANDLORD)" 5)"
check "At least 2 administrators"                 yes "$(at_least "$(section_count usersByRole ADMIN)" 2)"
check "At least 7 approved listings"              yes "$(at_least "$(section_count listingsByStatus APPROVED)" 7)"
check "A pending listing exists (approval queue)" yes "$(at_least "$(section_count listingsByStatus PENDING)" 1)"
check "Draft listings exist"                      yes "$(at_least "$(section_count listingsByStatus DRAFT)" 2)"
check "Approved reservations exist"               yes "$(at_least "$(section_count reservationsByStatus APPROVED)" 6)"
check "Pending reservations exist"                yes "$(at_least "$(section_count reservationsByStatus PENDING)" 5)"
check "A declined reservation exists"             yes "$(at_least "$(section_count reservationsByStatus DECLINED)" 1)"
check "A cancelled reservation exists"            yes "$(at_least "$(section_count reservationsByStatus CANCELLED)" 1)"
check "A completed reservation exists"            yes "$(at_least "$(section_count reservationsByStatus COMPLETED)" 1)"
check "At least 6 visible reviews"                yes "$(at_least "$(section_count reviewsByStatus VISIBLE)" 6)"
check "A landlord verification is pending"        yes "$(at_least "$(grep -o '"pendingLandlordVerifications":[0-9]*' "$BODY" | cut -d: -f2)" 1)"

echo; echo "== What students see =="
check "Student browses all listings"              200 "$(status "$BASE/api/listings?size=50" -H "$S1")"
check "At least 7 approved listings visible"      yes "$(at_least "$(total_items)" 7)"
check "Sunrise Boarding House is listed"          yes "$(has 'Sunrise Boarding House (Demo)')"
check "A Mandaue listing is listed"               yes "$(has 'Mandaue Centro Residences (Demo)')"
check "A UC Main listing is listed"               yes "$(has 'Sanciangko Student Dorm (Demo)')"
check "Pending listing is hidden"                 no  "$(has 'Jakosalem Heritage Rooms (Demo)')"
check "Draft listings are hidden"                 no  "$(has "Mandaue Plaza Boarders' Inn (Demo)")"
check "Pending listing detail -> 404"             404 "$(status "$BASE/api/listings/demo-house-06" -H "$S1")"
check "Draft listing 9 detail -> 404"             404 "$(status "$BASE/api/listings/demo-house-09" -H "$S1")"
check "Draft listing 10 detail -> 404"            404 "$(status "$BASE/api/listings/demo-house-10" -H "$S1")"
check "Sunrise detail opens"                      200 "$(status "$BASE/api/listings/demo-house-01" -H "$S1")"
check "Sunrise has 3 free slots (6 rooms, 3 approved)" yes "$(has '"totalAvailableSlots":3')"
check "Sunrise rating is 4.5"                     yes "$(has '"avgRating":4.5')"
check "Sunrise has 2 reviews"                     yes "$(has '"reviewCount":2')"
check "Sunrise has 3 photos"                      3   "$(grep -o 'picsum.photos/seed/bhf-demo-1-' "$BODY" | wc -l | tr -d ' ')"
check "Sunrise lowest price is 3500"              yes "$(has '"minPrice":3500.0')"
check "Sunrise shows distance to UC Banilad"      yes "$(has 'University of Cebu - Banilad Campus')"
check "Sunrise hides the landlord id"             no  "$(has 'landlordId')"
check "Lodge has 11 free slots"                   yes "$(status "$BASE/api/listings/demo-house-02" -H "$S1" >/dev/null; has '"totalAvailableSlots":11')"
check "Cuenco Study Nook is fully booked (0)"     yes "$(status "$BASE/api/listings/demo-house-03" -H "$S1" >/dev/null; has '"totalAvailableSlots":0')"
check "Kasambagan has 5 free slots"               yes "$(status "$BASE/api/listings/demo-house-04" -H "$S1" >/dev/null; has '"totalAvailableSlots":5')"
check "Sanciangko dorm has 11 free slots"         yes "$(status "$BASE/api/listings/demo-house-05" -H "$S1" >/dev/null; has '"totalAvailableSlots":11')"
check "Briones has 10 free slots (stay completed)" yes "$(status "$BASE/api/listings/demo-house-07" -H "$S1" >/dev/null; has '"totalAvailableSlots":10')"
check "Mandaue Centro has 6 free slots"           yes "$(status "$BASE/api/listings/demo-house-08" -H "$S1" >/dev/null; has '"totalAvailableSlots":6')"
check "Search within 200 m of UC Banilad"         200 "$(status "$BASE/api/listings?campusId=uc-banilad&maxDistanceM=200&size=50" -H "$S1")"
check "That search finds Sunrise"                 yes "$(has 'Sunrise Boarding House (Demo)')"
check "Bedspace filter finds Briones"             yes "$(status -G "$BASE/api/listings" --data-urlencode "q=(Demo)" -d roomType=BEDSPACE -d size=50 -H "$S1" >/dev/null; has 'Briones Budget Bedspace (Demo)')"
check "Price under 2000 finds Cuenco"             yes "$(status -G "$BASE/api/listings" --data-urlencode "q=(Demo)" -d maxPrice=2000 -d size=50 -H "$S1" >/dev/null; has 'Cuenco Study Nook (Demo)')"
check "Rating 4.5+ finds Sunrise"                 yes "$(status -G "$BASE/api/listings" --data-urlencode "q=(Demo)" -d minRating=4.5 -d size=50 -H "$S1" >/dev/null; has 'Sunrise Boarding House (Demo)')"
check "Rating 4.5+ excludes Briones (3.0)"        no  "$(has 'Briones Budget Bedspace (Demo)')"

echo; echo "== Nearby alerts (Android) =="
check "Nearby UC Banilad, 500 m"                  200 "$(status "$BASE/api/listings/nearby?latitude=10.3396&longitude=123.9126&radius=500" -H "$S1")"
check "Finds Sunrise"                             yes "$(has 'Sunrise Boarding House (Demo)')"
check "Finds the Lodge"                           yes "$(has "Banilad Scholars' Lodge (Demo)")"
check "Fully booked Cuenco never notifies"        no  "$(has 'Cuenco Study Nook (Demo)')"
check "Shows the lowest available price"          yes "$(has '"monthlyPrice":3500.0')"
check "Nearby UC Main finds the dorm"             yes "$(status "$BASE/api/listings/nearby?latitude=10.29800&longitude=123.89800&radius=300" -H "$S1" >/dev/null; has 'Sanciangko Student Dorm (Demo)')"
check "Pending listing never notifies"            no  "$(status "$BASE/api/listings/nearby?latitude=10.29800&longitude=123.89800&radius=600" -H "$S1" >/dev/null; has 'Jakosalem Heritage Rooms (Demo)')"
check "Nearby Mandaue finds Centro Residences"    yes "$(status "$BASE/api/listings/nearby?latitude=10.3285&longitude=123.9420&radius=300" -H "$S1" >/dev/null; has 'Mandaue Centro Residences (Demo)')"

echo; echo "== Reservations of the demo students =="
check "Student 1 reservations"                    200 "$(status "$BASE/api/reservations/mine" -H "$S1")"
check "Student 1 has an approved stay"            yes "$(has '"status":"APPROVED"')"
check "Student 1 has a completed stay"            yes "$(has '"status":"COMPLETED"')"
check "Student 3 has a pending request"          yes "$(status "$BASE/api/reservations/mine" -H "$S3" >/dev/null; has '"status":"PENDING"')"
check "Student 4 was declined with a reason"      yes "$(status "$BASE/api/reservations/mine" -H "$S4" >/dev/null; has 'reserved for returning tenants')"
check "Student 5 cancelled one"                   yes "$(status "$BASE/api/reservations/mine" -H "$S5" >/dev/null; has '"status":"CANCELLED"')"
check "Student 1 cannot request the same room twice" 409 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S1" -d '{"listingId":"demo-house-01","roomId":"demo-house-01-single"}')"
check "A fully booked room refuses requests"      409 "$(status -X POST "$BASE/api/reservations" -H "$JSON" -H "$S3" -d '{"listingId":"demo-house-03","roomId":"demo-house-03-bed"}')"
check "Landlord 1 sees pending requests"          200 "$(status "$BASE/api/landlord/reservations?status=PENDING" -H "$L1")"
check "Including Ana Reyes"                       yes "$(has 'Ana Reyes')"
check "Pending hides the contact number"          no  "$(has 'studentContactNumber')"
check "Landlord 1 sees approved tenants"          200 "$(status "$BASE/api/landlord/reservations?status=APPROVED" -H "$L1")"
check "Approved tenants share their contact"      yes "$(has '09170000101')"
check "Landlord 2 sees two approved (full house)" yes "$(status "$BASE/api/landlord/stats" -H "$L2" >/dev/null; at_least "$(section_count reservationsByStatus APPROVED)" 2)"
check "Landlord 1 stats: 2 reviews"               yes "$(status "$BASE/api/landlord/stats" -H "$L1" >/dev/null; has '"totalReviews":2')"
check "Landlord 1 stats: average 4.5"             yes "$(has '"averageRating":4.5')"

echo; echo "== Reviews =="
check "Reviews of Sunrise"                        200 "$(status "$BASE/api/listings/demo-house-01/reviews" -H "$S4")"
check "Shows shortened names"                     yes "$(has 'Maria S.')"
check "Shows a second reviewer"                   yes "$(has 'Juan C.')"
check "Shows the review text"                     yes "$(has 'very responsive owner')"
check "Pending stay cannot be reviewed"           409 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S3" -d '{"reservationId":"demo-res-03","rating":5}')"
check "A stay cannot be reviewed twice"           409 "$(status -X POST "$BASE/api/reviews" -H "$JSON" -H "$S1" -d '{"reservationId":"demo-res-01","rating":1}')"

echo; echo "== Saved listings =="
check "Student 3 saved list"                      200 "$(status "$BASE/api/saved" -H "$S3")"
check "Student 3 saved 4 listings"                4   "$(grep -o '"id":"demo-house-[0-9]*"' "$BODY" | wc -l | tr -d ' ')"
check "Includes Kasambagan"                       yes "$(has 'Kasambagan Budget Rooms (Demo)')"
check "Student 1 saved 3 listings"                3   "$(status "$BASE/api/saved" -H "$S1" >/dev/null; grep -o '"id":"demo-house-[0-9]*"' "$BODY" | wc -l | tr -d ' ')"
check "Student 4 saved the full house"            yes "$(status "$BASE/api/saved" -H "$S4" >/dev/null; has 'Cuenco Study Nook (Demo)')"

echo; echo "== Notifications =="
check "Landlord 1 notifications"                  200 "$(status "$BASE/api/notifications" -H "$L1")"
check "Has a new-request notification"            yes "$(has 'NEW_RESERVATION_REQUEST')"
check "Has a listing-approval notification"       yes "$(has 'LISTING_APPROVAL_RESULT')"
check "Has a verification notification"           yes "$(has 'LANDLORD_VERIFICATION_RESULT')"
check "Has a cancellation notification"           yes "$(has 'RESERVATION_CANCELLED')"
check "Landlord 1 has unread notifications"       no  "$(status "$BASE/api/notifications/unread-count" -H "$L1" >/dev/null; has '"unread":0')"
check "Student 4 was told about the decline"      yes "$(status "$BASE/api/notifications" -H "$S4" >/dev/null; has 'RESERVATION_DECLINED')"
check "Student 7 was told about the approval"     yes "$(status "$BASE/api/notifications" -H "$S7" >/dev/null; has 'RESERVATION_APPROVED')"

echo; echo "== Landlord verification and approval queue =="
check "Landlord 5 verification is pending"        200 "$(status "$BASE/api/landlord/verification" -H "$L5")"
check "Status is PENDING"                         yes "$(has '"status":"PENDING"')"
check "Unverified landlord 5 cannot submit"       403 "$(status -X POST "$BASE/api/landlord/listings/demo-house-09/submit" -H "$L5")"
check "Landlord 5 sees own drafts"                yes "$(status "$BASE/api/landlord/listings" -H "$L5" >/dev/null; has "Mandaue Plaza Boarders' Inn (Demo)")"
check "Admin sees landlord 5 waiting"             yes "$(status "$BASE/api/admin/landlords?status=PENDING" -H "$ADM" >/dev/null; has 'landlord5@gmail.com')"
check "Admin sees the pending listing"            yes "$(status "$BASE/api/admin/listings?status=PENDING" -H "$ADM" >/dev/null; has 'Jakosalem Heritage Rooms (Demo)')"
check "Landlord 3 sees it as PENDING"             yes "$(status "$BASE/api/landlord/listings" -H "$L3" >/dev/null; has '"status":"PENDING"')"
check "Verified landlord 1 is VERIFIED"           yes "$(status "$BASE/api/users/me" -H "$L1" >/dev/null; has '"landlordVerificationStatus":"VERIFIED"')"

echo; echo "== Reset (administrators only) =="
check "No token cannot reset"                     401 "$(status -X POST "$BASE/api/admin/dev/reset-demo")"
check "Student cannot reset"                      403 "$(status -X POST "$BASE/api/admin/dev/reset-demo" -H "$S1")"
check "Landlord cannot reset"                     403 "$(status -X POST "$BASE/api/admin/dev/reset-demo" -H "$L1")"
echo "      (resetting the demo data, this takes about a minute...)"
check "Admin resets the demo data"                200 "$(status -X POST "$BASE/api/admin/dev/reset-demo" -H "$ADM")"
check "Reset reports 17 accounts"                 yes "$(has '"accounts":17')"
check "Reset reports 10 listings"                 yes "$(has '"listings":10')"
check "Reset reports 14 reservations"             yes "$(has '"reservations":14')"
check "Reset reports 6 reviews"                   yes "$(has '"reviews":6')"
T1=$(login "student1@gmail.com")
check "Demo student logs in again"                yes "$(is_token "$T1")"
check "With the same role"                        STUDENT "$(status "$BASE/api/users/me" -H "Authorization: Bearer $T1" >/dev/null; role_of)"
check "The first admin still works"               yes "$(is_token "$(login admin@boardinghouse.com)")"
S1="Authorization: Bearer $T1"
check "Sunrise is back with rating 4.5"           yes "$(status "$BASE/api/listings/demo-house-01" -H "$S1" >/dev/null; has '"avgRating":4.5')"
check "And 3 free slots"                          yes "$(has '"totalAvailableSlots":3')"
check "No duplicate listings after the reset"     1   "$(status -G "$BASE/api/listings" --data-urlencode "q=Sunrise Boarding House (Demo)" -H "$S1" >/dev/null; total_items)"
check "Cuenco is fully booked again"              yes "$(status "$BASE/api/listings/demo-house-03" -H "$S1" >/dev/null; has '"totalAvailableSlots":0')"
check "Student 1 reservations are back"           yes "$(status "$BASE/api/reservations/mine" -H "$S1" >/dev/null; has '"status":"COMPLETED"')"

echo; echo "RESULT: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
