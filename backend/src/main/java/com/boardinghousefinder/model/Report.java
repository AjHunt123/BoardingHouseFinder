package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A user's report against a listing or a review: Firestore collection "reports". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Report {
    private String id;
    private String reporterId;
    private String reporterName;
    private ReportTargetType targetType;
    private String targetId;
    /** Listing name, or a short description of the review, so admins can read the queue at a glance. */
    private String targetLabel;
    private String reason;
    private String details;
    private ReportStatus status;
    private String resolutionNote;
    private String handledBy;
    private Instant resolvedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
