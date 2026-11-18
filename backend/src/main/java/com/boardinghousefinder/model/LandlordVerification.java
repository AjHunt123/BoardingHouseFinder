package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A landlord's identity/ownership verification request: Firestore collection "landlordVerifications". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandlordVerification {
    private String id;
    private String landlordId;
    private String landlordName;
    private String landlordEmail;
    private String idDocumentUrl;
    private String ownershipDocumentUrl;
    private String notes;
    private VerificationStatus status;
    /** The administrator's reason when rejecting. */
    private String remarks;
    private String reviewedBy;
    private Instant reviewedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
