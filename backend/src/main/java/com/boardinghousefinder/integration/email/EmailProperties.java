package com.boardinghousefinder.integration.email;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Settings for the external email service (Brevo). Every value comes from environment variables
 * (see application.properties) so no key or address is ever stored in the code.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.email")
public class EmailProperties {
    /** Master switch. When false (or when no API key is set) emails are skipped, nothing else changes. */
    private boolean enabled = true;
    private String apiKey = "";
    private String senderEmail = "";
    private String senderName = "BoardingHouse Finder";
    private String baseUrl = "https://api.brevo.com";
    /** How long we wait to open the connection, then to receive the answer. */
    private int connectTimeoutMs = 2000;
    private int readTimeoutMs = 4000;
    /** Total tries for one email (1 = no retry). Only timeouts and 5xx answers are retried. */
    private int maxAttempts = 2;

    public boolean isConfigured() {
        return enabled && apiKey != null && !apiKey.isBlank() && senderEmail != null && !senderEmail.isBlank();
    }
}
