package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.VerificationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record VerificationResponse(String id, String landlordId, String landlordName, String landlordEmail,
                                   String idDocumentUrl, String ownershipDocumentUrl, String notes,
                                   VerificationStatus status, String remarks, Instant reviewedAt,
                                   Instant createdAt) {
}
