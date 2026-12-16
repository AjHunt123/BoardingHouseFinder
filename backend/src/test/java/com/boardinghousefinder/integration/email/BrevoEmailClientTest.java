package com.boardinghousefinder.integration.email;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Tests the Brevo integration client against a fake server: no real email is sent and no key is needed. */
class BrevoEmailClientTest {

    private static final String URL = "https://api.brevo.test/v3/smtp/email";
    private static final EmailMessage MESSAGE = new EmailMessage("student@example.com", "Maria", "Hello", "<p>Hi</p>");

    private EmailProperties props;
    private MockRestServiceServer server;
    private BrevoEmailClient client;

    @BeforeEach
    void setUp() {
        props = new EmailProperties();
        props.setApiKey("test-key");
        props.setSenderEmail("sender@example.com");
        props.setBaseUrl("https://api.brevo.test");
        props.setMaxAttempts(2);
        RestClient.Builder builder = RestClient.builder().baseUrl(props.getBaseUrl());
        server = MockRestServiceServer.bindTo(builder).build();
        client = new BrevoEmailClient(props, builder.build());
    }

    @Test
    void sendsTheRequestAndMapsTheMessageId() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-key"))
                .andExpect(jsonPath("$.sender.email").value("sender@example.com"))
                .andExpect(jsonPath("$.to[0].email").value("student@example.com"))
                .andExpect(jsonPath("$.subject").value("Hello"))
                .andRespond(withSuccess("{\"messageId\":\"<abc@brevo>\"}", MediaType.APPLICATION_JSON));

        EmailResult result = client.send(MESSAGE);

        assertEquals(EmailResult.Status.SENT, result.status());
        assertEquals("<abc@brevo>", result.messageId());
        server.verify();
    }

    @Test
    void aWrongKeyFailsWithoutRetrying() {
        server.expect(times(1), requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        EmailResult result = client.send(MESSAGE);

        assertEquals(EmailResult.Status.FAILED, result.status());
        assertTrue(result.reason().contains("401"));
        server.verify(); // exactly one call: a 4xx is not retried
    }

    @Test
    void aServerErrorIsRetriedOnceThenReportedAsFailed() {
        server.expect(times(2), requestTo(URL)).andRespond(withServerError());

        EmailResult result = client.send(MESSAGE);

        assertEquals(EmailResult.Status.FAILED, result.status());
        server.verify();
    }

    @Test
    void aServerErrorThatRecoversOnTheRetryIsSent() {
        server.expect(requestTo(URL)).andRespond(withServerError());
        server.expect(requestTo(URL))
                .andRespond(withSuccess("{\"messageId\":\"ok\"}", MediaType.APPLICATION_JSON));

        assertEquals(EmailResult.Status.SENT, client.send(MESSAGE).status());
        server.verify();
    }

    @Test
    void anUnreachableServiceFailsInsteadOfThrowing() {
        server.expect(times(2), requestTo(URL)).andRespond(request -> {
            throw new IOException("connection refused");
        });

        EmailResult result = client.send(MESSAGE);

        assertEquals(EmailResult.Status.FAILED, result.status());
        assertNull(result.messageId());
    }

    @Test
    void withoutAKeyTheEmailIsSkippedAndNothingIsCalled() {
        props.setApiKey("");

        EmailResult result = client.send(MESSAGE);

        assertEquals(EmailResult.Status.SKIPPED, result.status());
        server.verify(); // no request was expected and none was made
    }
}
