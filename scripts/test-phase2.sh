#!/usr/bin/env bash
# Phase 2 automatic checks: registration, login tokens, and role-based access.
# Start the backend first (cd backend && mvn spring-boot:run), then in a SECOND terminal:
#     bash scripts/test-phase2.sh
# Needs the secret/variable FIREBASE_WEB_API_KEY to be set for the BACKEND (used by /api/dev/login).

BASE="${BASE:-http://localhost:8080}"
PASS=0; FAIL=0
STAMP=$(date +%s)
BODY=/tmp/bhf_body.txt
JSON='Content-Type: application/json'

# status <curl args...>  -> prints the HTTP status code, saves the response body
status() { curl -s -o "$BODY" -w "%{http_code}" "$@"; }

check() { # check <name> <expected> <actual>
  if [ "$2" = "$3" ]; then echo "PASS  $1"; PASS=$((PASS+1));
  else echo "FAIL  $1  (expected $2, got $3)"; echo "        response: $(head -c 300 "$BODY")"; FAIL=$((FAIL+1)); fi
}

login() { # login <email> <password> -> prints the token, or the error text
  curl -s -X POST "$BASE/api/dev/login" -H "$JSON" -d "{\"email\":\"$1\",\"password\":\"$2\"}" \
    | sed -E 's/.*"idToken":"([^"]+)".*/\1/'
}
looks_like_token() { [ "${#1}" -gt 200 ] && echo yes || echo no; }

STUDENT_EMAIL="student_${STAMP}@example.com"
LANDLORD_EMAIL="landlord_${STAMP}@example.com"

echo "== Public endpoints =="
check "Health check is public"                200 "$(status "$BASE/api/health/firestore")"

echo; echo "== Registration =="
check "Weak password is rejected"             400 "$(status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d "{\"email\":\"weak_${STAMP}@example.com\",\"password\":\"abc\",\"fullName\":\"Weak\",\"role\":\"STUDENT\"}")"
check "Bad email is rejected"                 400 "$(status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d '{"email":"not-an-email","password":"Test1234","fullName":"Bad","role":"STUDENT"}')"
check "Cannot register as ADMIN"              403 "$(status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d "{\"email\":\"evil_${STAMP}@example.com\",\"password\":\"Test1234\",\"fullName\":\"Evil\",\"role\":\"ADMIN\"}")"
check "Register a student"                    201 "$(status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d "{\"email\":\"$STUDENT_EMAIL\",\"password\":\"Test1234\",\"fullName\":\"Test Student\",\"contactNumber\":\"09171234567\",\"role\":\"STUDENT\"}")"
check "Register a landlord"                   201 "$(status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d "{\"email\":\"$LANDLORD_EMAIL\",\"password\":\"Test1234\",\"fullName\":\"Test Landlord\",\"role\":\"LANDLORD\"}")"
check "Same email twice is rejected"          409 "$(status -X POST "$BASE/api/auth/register" -H "$JSON" \
  -d "{\"email\":\"$STUDENT_EMAIL\",\"password\":\"Test1234\",\"fullName\":\"Again\",\"role\":\"STUDENT\"}")"

echo; echo "== Login tokens (dev login) =="
STUDENT_TOKEN=$(login "$STUDENT_EMAIL" "Test1234")
LANDLORD_TOKEN=$(login "$LANDLORD_EMAIL" "Test1234")
ADMIN_TOKEN=$(login "admin@boardinghouse.com" "Demo123!")
check "Student receives a token"              yes "$(looks_like_token "$STUDENT_TOKEN")"
check "Landlord receives a token"             yes "$(looks_like_token "$LANDLORD_TOKEN")"
check "Admin receives a token"                yes "$(looks_like_token "$ADMIN_TOKEN")"

echo; echo "== Protected endpoints =="
check "No token -> 401"                       401 "$(status "$BASE/api/users/me")"
check "Garbage token -> 401"                  401 "$(status "$BASE/api/users/me" -H "Authorization: Bearer abc.def.ghi")"
check "Student reads own profile"             200 "$(status "$BASE/api/users/me" -H "Authorization: Bearer $STUDENT_TOKEN")"
check "Profile shows role STUDENT"            yes "$(grep -q '"role":"STUDENT"' "$BODY" && echo yes || echo no)"
check "Landlord profile is PENDING verification" yes "$(status "$BASE/api/users/me" -H "Authorization: Bearer $LANDLORD_TOKEN" >/dev/null; grep -q '"landlordVerificationStatus":"PENDING"' "$BODY" && echo yes || echo no)"
check "Student updates own profile"           200 "$(status -X PUT "$BASE/api/users/me" -H "$JSON" -H "Authorization: Bearer $STUDENT_TOKEN" \
  -d '{"fullName":"Renamed Student","contactNumber":"09170000000"}')"
check "Update with empty name is rejected"    400 "$(status -X PUT "$BASE/api/users/me" -H "$JSON" -H "Authorization: Bearer $STUDENT_TOKEN" \
  -d '{"fullName":"","contactNumber":"09170000000"}')"

echo; echo "== Role-based access =="
check "Student -> student area"               200 "$(status "$BASE/api/role-check/student"  -H "Authorization: Bearer $STUDENT_TOKEN")"
check "Student -> landlord area is blocked"   403 "$(status "$BASE/api/role-check/landlord" -H "Authorization: Bearer $STUDENT_TOKEN")"
check "Student -> admin area is blocked"      403 "$(status "$BASE/api/role-check/admin"    -H "Authorization: Bearer $STUDENT_TOKEN")"
check "Landlord -> landlord area"             200 "$(status "$BASE/api/role-check/landlord" -H "Authorization: Bearer $LANDLORD_TOKEN")"
check "Landlord -> admin area is blocked"     403 "$(status "$BASE/api/role-check/admin"    -H "Authorization: Bearer $LANDLORD_TOKEN")"
check "Admin -> admin area"                   200 "$(status "$BASE/api/role-check/admin"    -H "Authorization: Bearer $ADMIN_TOKEN")"
check "Admin -> student area is blocked"      403 "$(status "$BASE/api/role-check/student"  -H "Authorization: Bearer $ADMIN_TOKEN")"
check "Admin has an admin profile"            200 "$(status "$BASE/api/users/me" -H "Authorization: Bearer $ADMIN_TOKEN")"

echo; echo "== Other errors are tidy =="
check "Unknown URL -> 404"                    404 "$(status "$BASE/api/nope" -H "Authorization: Bearer $STUDENT_TOKEN")"
check "Wrong method -> 405"                   405 "$(status -X DELETE "$BASE/api/users/me" -H "Authorization: Bearer $STUDENT_TOKEN")"

echo; echo "RESULT: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
