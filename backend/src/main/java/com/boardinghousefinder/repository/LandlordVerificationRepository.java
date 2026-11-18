package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.LandlordVerification;
import com.boardinghousefinder.model.VerificationStatus;

import java.util.List;

public interface LandlordVerificationRepository {

    /** Saves the request. When it has no id yet, one is created and set on the object. */
    LandlordVerification save(LandlordVerification verification);

    List<LandlordVerification> findByLandlord(String landlordId);

    List<LandlordVerification> findByStatus(VerificationStatus status);
}
