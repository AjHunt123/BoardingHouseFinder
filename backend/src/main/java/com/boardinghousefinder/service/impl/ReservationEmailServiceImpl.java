package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.integration.email.EmailClient;
import com.boardinghousefinder.integration.email.EmailMessage;
import com.boardinghousefinder.integration.email.EmailResult;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.ReservationEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.util.Optional;

/** Builds the email for a reservation event and hands it to the EmailClient (the integration client). */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationEmailServiceImpl implements ReservationEmailService {

    private final UserRepository userRepository;
    private final EmailClient emailClient;

    @Override
    public EmailResult notifyLandlordOfRequest(Reservation r) {
        String text = esc(r.getStudentName()) + " asked to reserve <b>" + esc(r.getRoomLabel()) + "</b> at <b>"
                + esc(r.getBoardingHouseName()) + "</b>." + (r.getMessage() == null ? "" : "<br>Message: " + esc(r.getMessage()))
                + "<br>Open the app and go to Requests to approve or decline it.";
        return send(r.getLandlordId(), "New reservation request - BoardingHouse Finder", text);
    }

    @Override
    public EmailResult notifyStudentApproved(Reservation r) {
        String text = "Good news! Your request for <b>" + esc(r.getRoomLabel()) + "</b> at <b>"
                + esc(r.getBoardingHouseName()) + "</b> was <b>approved</b>. The landlord will share the next steps.";
        return send(r.getStudentId(), "Your reservation was approved - BoardingHouse Finder", text);
    }

    @Override
    public EmailResult notifyStudentDeclined(Reservation r) {
        String text = "Your request for <b>" + esc(r.getRoomLabel()) + "</b> at <b>" + esc(r.getBoardingHouseName())
                + "</b> was declined." + (r.getDecisionNote() == null ? "" : "<br>Reason: " + esc(r.getDecisionNote()))
                + "<br>You can look for another room in the app.";
        return send(r.getStudentId(), "Your reservation was declined - BoardingHouse Finder", text);
    }

    private EmailResult send(String recipientUid, String subject, String htmlText) {
        try {
            Optional<UserAccount> user = userRepository.findById(recipientUid);
            if (user.isEmpty() || user.get().getEmail() == null || user.get().getEmail().isBlank()) {
                return EmailResult.skipped("The user has no email address on file.");
            }
            UserAccount u = user.get();
            String html = "<div style=\"font-family:Arial,sans-serif;font-size:14px\"><p>Hello " + esc(u.getFullName())
                    + ",</p><p>" + htmlText + "</p><p>- BoardingHouse Finder</p></div>";
            return emailClient.send(new EmailMessage(u.getEmail(), u.getFullName(), subject, html));
        } catch (RuntimeException e) {
            // Even a database hiccup while looking up the address must not break the reservation.
            log.warn("Could not prepare the reservation email: {}", e.getClass().getSimpleName());
            return EmailResult.failed("Could not prepare the email.");
        }
    }

    /** User-written text (names, messages, notes) is escaped so it cannot inject HTML into the email. */
    private static String esc(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }
}
