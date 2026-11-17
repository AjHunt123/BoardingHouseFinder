package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.VerificationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** What the API shows about a user. Never contains the password. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(String uid, String email, String fullName, String contactNumber,
                           Role role, AccountStatus accountStatus,
                           VerificationStatus landlordVerificationStatus, Instant createdAt) {
}
