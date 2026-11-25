package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.Role;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ActivityResponse(String id, String uid, String email, Role role, String action, Instant timestamp) {
}
