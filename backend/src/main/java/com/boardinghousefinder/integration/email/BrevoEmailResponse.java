package com.boardinghousefinder.integration.email;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Brevo answers 201 with {"messageId": "..."}. Anything else in the answer is ignored. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BrevoEmailResponse(String messageId) {
}
