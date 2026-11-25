package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** A user with their online status, for the administrator's "User activity" screen. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserPresenceResponse(String uid, String email, String fullName, Role role,
                                   AccountStatus accountStatus, boolean online,
                                   Instant lastSeen, Instant lastLoginAt, Instant lastLogoutAt) {
}
