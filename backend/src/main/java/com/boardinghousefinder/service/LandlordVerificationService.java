package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.VerificationRequest;
import com.boardinghousefinder.dto.VerificationResponse;

/** The landlord's side of verification: send documents, check the outcome. */
public interface LandlordVerificationService {

    VerificationResponse submit(String landlordUid, VerificationRequest request);

    /** The latest request; throws NotFoundException when none was sent yet. */
    VerificationResponse latest(String landlordUid);
}
