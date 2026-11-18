package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.VerificationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AdminUserResponse(String uid, String email, String fullName, String contactNumber, Role role,
                                AccountStatus accountStatus, String statusNote,
                                VerificationStatus landlordVerificationStatus, Instant createdAt) {
}
