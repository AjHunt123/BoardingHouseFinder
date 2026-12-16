package com.boardinghousefinder.integration.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

/**
 * Integration client for Brevo (transactional email API).
 * <ul>
 *   <li>Endpoint: POST {baseUrl}/v3/smtp/email with the header "api-key".</li>
 *   <li>Timeouts: connect and read timeouts come from EmailProperties, so a slow service cannot hang a request.</li>
 *   <li>Retry: a timeout or a 5xx answer is retried (up to maxAttempts); a 4xx (for example a wrong key) is not.</li>
 *   <li>Failure: never throws. The caller receives EmailResult.FAILED and continues.</li>
 *   <li>Security: the API key and the email text are never written to the log.</li>
 * </ul>
 */
@Slf4j
@Component
public class BrevoEmailClient implements EmailClient {

    private static final String SEND_PATH = "/v3/smtp/email";

    private final EmailProperties props;
    private final RestClient http;

    @Autowired
    public BrevoEmailClient(EmailProperties props) {
        this(props, buildRestClient(props));
    }

    /** Used by tests to plug in a fake server. */
    BrevoEmailClient(EmailProperties props, RestClient http) {
        this.props = props;
        this.http = http;
    }

    private static RestClient buildRestClient(EmailProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.getConnectTimeoutMs());
        factory.setReadTimeout(props.getReadTimeoutMs());
        return RestClient.builder().baseUrl(props.getBaseUrl()).requestFactory(factory).build();
    }

    @Override
    public EmailResult send(EmailMessage message) {
        if (!props.isConfigured()) {
            return EmailResult.skipped("Email is switched off or not configured.");
        }
        BrevoEmailRequest body = new BrevoEmailRequest(
                new BrevoEmailRequest.Party(props.getSenderName(), props.getSenderEmail()),
                List.of(new BrevoEmailRequest.Party(message.toName(), message.toEmail())),
                message.subject(), message.htmlBody());

        int attempts = Math.max(1, props.getMaxAttempts());
        String lastReason = "Unknown error.";
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                BrevoEmailResponse reply = http.post().uri(SEND_PATH)
                        .header("api-key", props.getApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(BrevoEmailResponse.class);
                return EmailResult.sent(reply == null ? null : reply.messageId());
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                lastReason = "Email service answered HTTP " + status + ".";
                log.warn("Email attempt {}/{} failed: HTTP {}", attempt, attempts, status);
                if (status < 500) {
                    break; // our request or key is wrong: trying again will not help
                }
            } catch (ResourceAccessException e) {
                lastReason = "Email service did not answer in time or could not be reached.";
                log.warn("Email attempt {}/{} failed: {}", attempt, attempts, e.getClass().getSimpleName());
            } catch (RuntimeException e) {
                lastReason = "Unexpected error while sending email.";
                log.warn("Email attempt {}/{} failed: {}", attempt, attempts, e.getClass().getSimpleName());
                break;
            }
        }
        return EmailResult.failed(lastReason);
    }
}
