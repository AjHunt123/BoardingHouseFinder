package com.boardinghousefinder.integration.email;

/** Port to the external email system. Implementations must not throw: they return an EmailResult. */
public interface EmailClient {

    EmailResult send(EmailMessage message);
}
