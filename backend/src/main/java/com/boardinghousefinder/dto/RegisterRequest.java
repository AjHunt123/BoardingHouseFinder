package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 255)
        String email,

        @NotBlank
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
                 message = "Password must be 8-64 characters and contain at least one letter and one number.")
        String password,

        @NotBlank @Size(max = 150)
        String fullName,

        @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$", message = "Contact number looks invalid.")
        String contactNumber,

        @NotNull(message = "Role is required: STUDENT or LANDLORD.")
        Role role
) {
}
