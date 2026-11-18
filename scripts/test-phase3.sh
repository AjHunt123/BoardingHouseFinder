#!/usr/bin/env bash
# Phase 3 automatic checks: listings, rooms, approval, search filters, nearby, ownership.
# Start the backend first, then in a SECOND terminal:   bash scripts/test-phase3.sh
# Each run creates a few test listings (they are archived at the end) and 3 test accounts.

BASE="${BASE:-http://localhost:8080}"
PASS=0; FAIL=0
STAMP=$(date +%s)
BODY=/tmp/bhf_body3.txt
JSON='Content-Type: application/json'

status() { curl -s -o "$BODY" -w "%{http_code}" "$@"; }
has()    { grep -qF -- "$1" "$BODY" && echo yes || echo no; }       # does the last response contain text?
check()  { # check <name> <expected> <actual>
  if [ "$2" = "$3" ]; then echo "PASS  $1"; PASS=$((PASS+1));
  else echo "FAIL  $1  (expected $2, got $3)"; echo "        response: $(head -c 400 "$BODY")"; FAIL=$((FAIL+1)); fi
}
login() { curl -s -X POST "$BASE/api/dev/login" -H "$JSON" -d "{\"email\":\"$1\",\"password\":\"$2\"}" | sed -E 's/.*"idToken":"([^"]+)".*/\1/'; }
listing_id() { grep -o '"id":"[^"]*"' "$BODY" | head -1 | cut -d'"' -f4; }
first_room_id() { grep -o '"rooms":\[{"id":"[^"]*"' "$BODY" | head -1 | sed -E 's/.*"id":"//; s/"$//'; }
listing_json() { # name lat lng photo_count [amenities-json]
  local photos="" i am="$5"
  [ -z "$am" ] && am='["wifi","laundry"]'
  for i in $(seq 1 "$4"); do photos="$photos\"https://example.com/photo$i.jpg\","; done
  photos="${photos%,}"
  echo "{\"name\":\"$1\",\"description\":\"Automated test listing\",\"addressLine\":\"Test St.\",\"city\":\"Cebu City\",\"latitude\":$2,\"longitude\":$3,\"houseRules\":\"No smoking\",\"amenityIds\":$am,\"photoUrls\":[${photos}],\"geofenceRadiusM\":300}"
}
room_json() { echo "{\"roomType\":\"$1\",\"label\":\"$2\",\"monthlyPrice\":$3,\"totalSlots\":$4$5}"; }

NAME_A="Sunrise Test House $STAMP"
NAME_SHORT="Short Photos House $STAMP"
NAME_FULL="Fully Booked House $STAMP"
# about 144 m from the UC Banilad campus point
LAT=10.3395; LNG=123.9125

echo "== Setting up test accounts =="
for who in landA landB stud; do
  role=LANDLORD; [ "$who" = "stud" ] && role=STUDENT
  status -X POST "$BASE/api/auth/register" -H "$JSON" \
    -d "{\"email\":\"${who}_${STAMP}@example.com\",\"password\":\"Test1234\",\"fullName\":\"Test $who\",\"role\":\"$role\"}" >/dev/null
done
TL_A=$(login "landA_${STAMP}@example.com" "Test1234")
TL_B=$(login "landB_${STAMP}@example.com" "Test1234")
TS=$(login "stud_${STAMP}@example.com" "Test1234")
TADM=$(login "admin@boardinghouse.com" "Demo123!")
for t in "$TL_A" "$TL_B" "$TS" "$TADM"; do
  [ "${#t}" -gt 200 ] || { echo "Could not log in test accounts (is FIREBASE_WEB_API_KEY set for the backend?). Stopping."; exit 1; }
done
LA="Authorization: Bearer $TL_A"; LB="Authorization: Bearer $TL_B"; ST="Authorization: Bearer $TS"; AD="Authorization: Bearer $TADM"

# A landlord must be VERIFIED before submitting listings: send documents, then the admin verifies.
verify_landlord() { # $1 = landlord token
  status "$BASE/api/users/me" -H "Authorization: Bearer $1" >/dev/null
  local uid; uid=$(grep -o '"uid":"[^"]*"' "$BODY" | head -1 | cut -d'"' -f4)
  status -X POST "$BASE/api/landlord/verification" -H "$JSON" -H "Authorization: Bearer $1" \
    -d '{"idDocumentUrl":"https://example.com/id.jpg","ownershipDocumentUrl":"https://example.com/title.jpg"}' >/dev/null
  status -X POST "$BASE/api/admin/landlords/$uid/verify" -H "$AD" >/dev/null
}
verify_landlord "$TL_A"

echo; echo "== Reference data =="
check "Student can list amenities"            200 "$(status "$BASE/api/amenities" -H "$ST")"
check "Amenities include wifi"                yes "$(has '"id":"wifi"')"
check "Student can list campuses"             200 "$(status "$BASE/api/campuses" -H "$ST")"
check "Campuses include UC Banilad"           yes "$(has '"id":"uc-banilad"')"
check "Amenities need a token"                401 "$(status "$BASE/api/amenities")"
check "Student cannot add a campus"           403 "$(status -X POST "$BASE/api/admin/campuses" -H "$JSON" -H "$ST" \
  -d '{"name":"X","latitude":10.1,"longitude":123.1}')"

echo; echo "== Creating listings (landlord) =="
check "Student cannot create a listing"       403 "$(status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$ST" -d "$(listing_json "$NAME_A" $LAT $LNG 3)")"
check "Landlord creates a listing"            201 "$(status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" -d "$(listing_json "$NAME_A" $LAT $LNG 3)")"
ID_A=$(listing_id)
check "New listing starts as DRAFT"           yes "$(has '"status":"DRAFT"')"
check "Unknown amenity is rejected"           400 "$(status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" -d "$(listing_json "Bad $STAMP" $LAT $LNG 3 '["nope"]')")"
check "Latitude 123 is rejected"              400 "$(status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" -d "$(listing_json "Bad $STAMP" 123 $LNG 3)")"
check "Non-https photo is rejected"           400 "$(status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" \
  -d "{\"name\":\"Bad\",\"addressLine\":\"x\",\"city\":\"y\",\"latitude\":10.3,\"longitude\":123.9,\"photoUrls\":[\"http://insecure.com/a.jpg\"]}")"
check "Landlord sees own listings"            200 "$(status "$BASE/api/landlord/listings" -H "$LA")"
check "Own list contains the new listing"     yes "$(has "$NAME_A")"

echo; echo "== Draft is hidden, submit rules =="
check "Draft not in student search"           200 "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -H "$ST")"
check "Search finds 0 drafts"                 yes "$(has '"totalItems":0')"
check "Draft detail is 404 for students"      404 "$(status "$BASE/api/listings/$ID_A" -H "$ST")"
check "Submit without rooms is rejected"      400 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/submit" -H "$LA")"
check "Add a SINGLE room (3500, 4 slots)"     201 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/rooms" -H "$JSON" -H "$LA" -d "$(room_json SINGLE "Single room" 3500 4)")"
ROOM_ID=$(first_room_id)
check "Available slots above total rejected"  400 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/rooms" -H "$JSON" -H "$LA" -d "$(room_json DOUBLE "Bad" 2500 2 ',"availableSlots":5')")"
check "Add a DOUBLE room (2500, 2 slots)"     201 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/rooms" -H "$JSON" -H "$LA" -d "$(room_json DOUBLE "Double room" 2500 2)")"
check "Listing reports 6 free slots"          yes "$(has '"totalAvailableSlots":6')"
check "Listing shows lowest price 2500"       yes "$(has '"minPrice":2500.0')"
check "Update the single room price"          200 "$(status -X PUT "$BASE/api/landlord/listings/$ID_A/rooms/$ROOM_ID" -H "$JSON" -H "$LA" -d "$(room_json SINGLE "Single room" 3000 4)")"
check "Room price changed to 3000"            yes "$(has '"monthlyPrice":3000.0')"
check "Create a listing with only 2 photos"    201 "$(status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" -d "$(listing_json "$NAME_SHORT" $LAT $LNG 2)")"
ID_SHORT=$(listing_id)
status -X POST "$BASE/api/landlord/listings/$ID_SHORT/rooms" -H "$JSON" -H "$LA" -d "$(room_json SINGLE "R" 2000 1)" >/dev/null
check "Submit with 2 photos is rejected"      400 "$(status -X POST "$BASE/api/landlord/listings/$ID_SHORT/submit" -H "$LA")"
check "Submit complete listing"               200 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/submit" -H "$LA")"
check "Listing is now PENDING"                yes "$(has '"status":"PENDING"')"
check "Submit twice is rejected"              409 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/submit" -H "$LA")"

echo; echo "== A landlord can only manage their own listings =="
check "Other landlord cannot read it"         404 "$(status "$BASE/api/landlord/listings/$ID_A" -H "$LB")"
check "Other landlord cannot edit it"         404 "$(status -X PUT "$BASE/api/landlord/listings/$ID_A" -H "$JSON" -H "$LB" -d "$(listing_json "Hijack" $LAT $LNG 3)")"
check "Other landlord cannot add a room"      404 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/rooms" -H "$JSON" -H "$LB" -d "$(room_json SINGLE "X" 1000 1)")"
check "Other landlord cannot archive it"      404 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/archive" -H "$LB")"

echo; echo "== Administrator approval =="
check "Student cannot approve"                403 "$(status -X POST "$BASE/api/admin/listings/$ID_A/approve" -H "$ST")"
check "Landlord cannot approve"               403 "$(status -X POST "$BASE/api/admin/listings/$ID_A/approve" -H "$LA")"
check "Pending detail still hidden"           404 "$(status "$BASE/api/listings/$ID_A" -H "$ST")"
check "Admin sees pending listings"           200 "$(status "$BASE/api/admin/listings?status=PENDING" -H "$AD")"
check "Pending list contains the listing"     yes "$(has "$NAME_A")"
check "Reject needs a reason"                 400 "$(status -X POST "$BASE/api/admin/listings/$ID_A/reject" -H "$JSON" -H "$AD" -d '{"reason":""}')"
check "Admin approves the listing"            200 "$(status -X POST "$BASE/api/admin/listings/$ID_A/approve" -H "$AD")"
check "Approving twice is rejected"           409 "$(status -X POST "$BASE/api/admin/listings/$ID_A/approve" -H "$AD")"

echo; echo "== Student browsing and filters =="
check "Student opens approved listing"        200 "$(status "$BASE/api/listings/$ID_A" -H "$ST")"
check "Student view hides the landlord id"    no  "$(has 'landlordId')"
check "Detail shows distance to campuses"     yes "$(has '"campusDistances"')"
check "Search by name"                        200 "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -H "$ST")"
check "Search finds the listing"              yes "$(has '"totalItems":1')"
check "maxPrice 1000 excludes it"             yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d maxPrice=1000 -H "$ST" >/dev/null; has '"totalItems":0')"
check "maxPrice 3000 includes it"             yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d maxPrice=3000 -H "$ST" >/dev/null; has '"totalItems":1')"
check "minPrice 5000 excludes it"             yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d minPrice=5000 -H "$ST" >/dev/null; has '"totalItems":0')"
check "roomType DOUBLE includes it"           yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d roomType=DOUBLE -H "$ST" >/dev/null; has '"totalItems":1')"
check "roomType STUDIO excludes it"           yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d roomType=STUDIO -H "$ST" >/dev/null; has '"totalItems":0')"
check "Amenities wifi+laundry include it"     yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d amenityIds=wifi,laundry -H "$ST" >/dev/null; has '"totalItems":1')"
check "Amenity pet-friendly excludes it"      yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d amenityIds=wifi,pet-friendly -H "$ST" >/dev/null; has '"totalItems":0')"
check "Within 2 km of UC Banilad"             yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d campusId=uc-banilad -d maxDistanceM=2000 -H "$ST" >/dev/null; has '"totalItems":1')"
check "Result shows distance to campus"       yes "$(has '"distanceToCampusM"')"
check "Within 10 m of UC Banilad excludes it" yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_A" -d campusId=uc-banilad -d maxDistanceM=10 -H "$ST" >/dev/null; has '"totalItems":0')"
check "Distance filter needs a campus"        400 "$(status -G "$BASE/api/listings" -d maxDistanceM=500 -H "$ST")"
check "Unknown campus is rejected"            400 "$(status -G "$BASE/api/listings" -d campusId=nope -d maxDistanceM=500 -H "$ST")"
check "Bad sort value is rejected"            400 "$(status -G "$BASE/api/listings" -d sort=BOGUS -H "$ST")"
check "Page size 999 is rejected"             400 "$(status -G "$BASE/api/listings" -d size=999 -H "$ST")"
check "Sort by distance works"                200 "$(status -G "$BASE/api/listings" -d campusId=uc-banilad -d sort=DISTANCE -H "$ST")"
check "Search needs a token"                  401 "$(status "$BASE/api/listings")"

echo; echo "== Nearby (Android proximity lookup) =="
check "Student asks nearby, 300 m"            200 "$(status "$BASE/api/listings/nearby?latitude=10.3396&longitude=123.9126&radius=300" -H "$ST")"
check "Nearby finds the approved listing"     yes "$(has "$NAME_A")"
check "Nearby result has distance + price"    yes "$(has '"distanceInMeters"')"
check "Far away finds nothing"                no  "$(status "$BASE/api/listings/nearby?latitude=10.30&longitude=123.90&radius=300" -H "$ST" >/dev/null; has "$NAME_A")"
check "Invalid latitude is rejected"          400 "$(status "$BASE/api/listings/nearby?latitude=200&longitude=123.9&radius=300" -H "$ST")"
check "Radius 5 m is rejected"                400 "$(status "$BASE/api/listings/nearby?latitude=10.3&longitude=123.9&radius=5" -H "$ST")"
check "Landlord cannot use nearby"            403 "$(status "$BASE/api/listings/nearby?latitude=10.3396&longitude=123.9126&radius=300" -H "$LA")"
check "Nearby needs a token"                  401 "$(status "$BASE/api/listings/nearby?latitude=10.3396&longitude=123.9126&radius=300")"

echo; echo "== Fully booked listing never notifies =="
check "Create a listing"                      201 "$(status -X POST "$BASE/api/landlord/listings" -H "$JSON" -H "$LA" -d "$(listing_json "$NAME_FULL" 10.3396 123.9126 3)")"
ID_FULL=$(listing_id)
check "Add a room with 0 free slots"          201 "$(status -X POST "$BASE/api/landlord/listings/$ID_FULL/rooms" -H "$JSON" -H "$LA" -d "$(room_json SINGLE "Full room" 2800 2 ',"availableSlots":0')")"
check "Submit it"                             200 "$(status -X POST "$BASE/api/landlord/listings/$ID_FULL/submit" -H "$LA")"
check "Admin approves it"                     200 "$(status -X POST "$BASE/api/admin/listings/$ID_FULL/approve" -H "$AD")"
check "It appears in normal search"           yes "$(status -G "$BASE/api/listings" --data-urlencode "q=$NAME_FULL" -H "$ST" >/dev/null; has '"totalItems":1')"
check "But nearby does NOT list it"           no  "$(status "$BASE/api/listings/nearby?latitude=10.3396&longitude=123.9126&radius=300" -H "$ST" >/dev/null; has "$NAME_FULL")"

echo; echo "== Archiving =="
check "Landlord archives the listing"         200 "$(status -X POST "$BASE/api/landlord/listings/$ID_A/archive" -H "$LA")"
check "Archived listing is ARCHIVED"          yes "$(has '"status":"ARCHIVED"')"
check "Archived detail is 404 for students"  404 "$(status "$BASE/api/listings/$ID_A" -H "$ST")"
check "Archived listing leaves nearby"        no  "$(status "$BASE/api/listings/nearby?latitude=10.3396&longitude=123.9126&radius=300" -H "$ST" >/dev/null; has "$NAME_A")"
check "Archived listing cannot be edited"     409 "$(status -X PUT "$BASE/api/landlord/listings/$ID_A" -H "$JSON" -H "$LA" -d "$(listing_json "$NAME_A" $LAT $LNG 3)")"
# tidy up the other test listings
status -X POST "$BASE/api/landlord/listings/$ID_FULL/archive" -H "$LA" >/dev/null
status -X POST "$BASE/api/landlord/listings/$ID_SHORT/archive" -H "$LA" >/dev/null

echo; echo "RESULT: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
