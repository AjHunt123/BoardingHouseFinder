package com.boardinghousefinder.integration.email;

import java.util.List;

/** The JSON body Brevo's "Send a transactional email" endpoint expects (POST /v3/smtp/email). */
public record BrevoEmailRequest(Party sender, List<Party> to, String subject, String htmlContent) {

    /** A sender or recipient. Brevo calls both {name, email}. */
    public record Party(String name, String email) {
    }
}
