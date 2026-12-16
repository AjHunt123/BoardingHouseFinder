# Email integration (Brevo) – external system #3

**What it is:** Brevo (formerly Sendinblue) is a third-party transactional email service. Our Spring Boot backend
calls its REST API; we do not build or own it.

**Where it is used (core feature, Room Reservation)**

| Event | Email goes to |
|---|---|
| Student requests a room | Landlord |
| Landlord approves | Student |
| Landlord declines (with note) | Student |

The in-app notification is always created too. The email is an extra copy.

## Request path (for the code-level demo)
React `LandlordReservationsPage` (Approve button) → `POST /api/landlord/reservations/{id}/approve`
→ `LandlordReservationController` (`@PreAuthorize("hasRole('LANDLORD')")`)
→ `LandlordReservationServiceImpl.approve` (one Firestore transaction: slot taken, reservation APPROVED, notification saved)
→ `ReservationEmailServiceImpl.notifyStudentApproved` (builds the email, looks up the student's address)
→ `BrevoEmailClient.send` (`RestClient`, `POST https://api.brevo.com/v3/smtp/email`, header `api-key`)
→ Brevo answers `201 {"messageId": "..."}` → mapped to `BrevoEmailResponse` → `EmailResult.SENT`
→ `ReservationMapper.forLandlord(reservation, "SENT")` → `ReservationResponse.emailStatus` → shown on web and Android.

## Resilience (what happens when Brevo is slow or down)
- Connect timeout 2 s, read timeout 4 s (`app.email.*`, see `application.properties`).
- Timeout or HTTP 5xx: retried once (`max-attempts=2`). HTTP 4xx (for example a wrong key): not retried.
- The client never throws. It returns `FAILED` and the approval stays saved, because the email is sent AFTER the database transaction.
- The landlord sees: "The email service is not responding, so no email was sent, but the student still got the in-app notification."
- Everything else in the app keeps working.

## Setup
1. Create a free account at https://www.brevo.com .
2. Brevo → Senders, domains & dedicated IPs → Senders → add and verify a sender email (Gmail works).
3. Brevo → SMTP & API → API Keys → create a key (starts with `xkeysib-`).
4. Add Codespaces secrets (GitHub → Settings → Codespaces → Secrets), repository access to BoardingHouseFinder:
   - `BREVO_API_KEY` = the key
   - `EMAIL_SENDER_ADDRESS` = the verified sender email
5. Rebuild or restart the Codespace so the backend sees the new environment variables.
6. For the email to arrive, the student account's email must be a real inbox you can open.
   Demo accounts such as `student1@gmail.com` are not yours: register a student with your own email for the demo.

Never put the key in code, in the README or on screen.

## Failure demo (user-level video)
Set `BREVO_API_KEY` to a wrong value (or `BREVO_BASE_URL` to `https://api.brevo.invalid`), restart the backend,
approve a request. Result: approval succeeds, the landlord banner says the email service is not responding, and
the student still gets the in-app notification. Restore the real values afterwards.

## Tests
`BrevoEmailClientTest` (fake server: success, wrong key, 5xx retry, recovery, unreachable, no key) and
`ReservationEmailServiceImplTest` (address lookup, HTML escaping, missing email, broken lookup). Run `mvn test`.
