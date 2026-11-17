package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.NotificationType;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record NotificationResponse(String id, NotificationType type, String title, String message,
                                   String referenceId, boolean read, Instant createdAt) {
}
