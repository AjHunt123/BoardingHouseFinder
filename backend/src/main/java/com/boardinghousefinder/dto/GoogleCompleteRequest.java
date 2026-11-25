package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.Role;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Sent once after a first-time Google sign-in, when the person picks what kind of account they want. */
public record GoogleCompleteRequest(
        @NotNull(message = "Role is required: STUDENT or LANDLORD.")
        Role role,

        @Size(max = 150)
        String fullName,

        @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$", message = "Contact number looks invalid.")
        String contactNumber
) {
}
