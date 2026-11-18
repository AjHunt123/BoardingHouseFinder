package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.VerificationResponse;
import com.boardinghousefinder.model.VerificationStatus;

import java.util.List;

/** The administrator's side of landlord verification. */
public interface LandlordVerificationAdminService {

    List<VerificationResponse> list(VerificationStatus status);

    VerificationResponse verify(String adminUid, String landlordUid);

    VerificationResponse reject(String adminUid, String landlordUid, String reason);
}
