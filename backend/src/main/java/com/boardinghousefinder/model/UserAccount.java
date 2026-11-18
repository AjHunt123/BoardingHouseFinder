package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A user profile stored in the Firestore collection "users" (document ID = Firebase uid). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccount {
    private String uid;
    private String email;
    private String fullName;
    private String contactNumber;
    private Role role;
    private AccountStatus accountStatus;
    /** Why the account was suspended or deactivated (shown to administrators). */
    private String statusNote;
    /** Only used for landlords; null for students and administrators. */
    private VerificationStatus landlordVerificationStatus;
    private Instant createdAt;
    private Instant updatedAt;
}
