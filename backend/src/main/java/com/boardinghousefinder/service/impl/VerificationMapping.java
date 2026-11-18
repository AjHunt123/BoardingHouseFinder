package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.VerificationResponse;
import com.boardinghousefinder.model.LandlordVerification;

final class VerificationMapping {

    private VerificationMapping() {
    }

    static VerificationResponse toResponse(LandlordVerification v) {
        return new VerificationResponse(v.getId(), v.getLandlordId(), v.getLandlordName(), v.getLandlordEmail(),
                v.getIdDocumentUrl(), v.getOwnershipDocumentUrl(), v.getNotes(), v.getStatus(),
                v.getRemarks(), v.getReviewedAt(), v.getCreatedAt());
    }
}
