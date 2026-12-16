package com.boardinghousefinder.integration.email;

/**
 * What happened when we tried to send. The code never throws for email problems: the caller gets
 * SENT, FAILED or SKIPPED and carries on, so a broken email service can never break a reservation.
 */
public record EmailResult(Status status, String messageId, String reason) {

    public enum Status { SENT, FAILED, SKIPPED }

    public static EmailResult sent(String messageId) {
        return new EmailResult(Status.SENT, messageId, null);
    }

    public static EmailResult failed(String reason) {
        return new EmailResult(Status.FAILED, null, reason);
    }

    public static EmailResult skipped(String reason) {
        return new EmailResult(Status.SKIPPED, null, reason);
    }
}
