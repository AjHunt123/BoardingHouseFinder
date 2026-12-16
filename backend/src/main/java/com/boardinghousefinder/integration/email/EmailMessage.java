package com.boardinghousefinder.integration.email;

/** An email our system wants to send. Independent of any provider, so Brevo can be replaced later. */
public record EmailMessage(String toEmail, String toName, String subject, String htmlBody) {
}
