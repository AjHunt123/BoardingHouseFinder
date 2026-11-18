package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.ReportStatus;
import com.boardinghousefinder.model.ReportTargetType;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** reporterId / reporterName are only filled for administrators. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReportResponse(String id, String reporterId, String reporterName, ReportTargetType targetType,
                             String targetId, String targetLabel, String reason, String details,
                             ReportStatus status, String resolutionNote, Instant resolvedAt, Instant createdAt) {
}
