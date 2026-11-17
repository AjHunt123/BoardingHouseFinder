package com.boardinghousefinder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 150)
        String fullName,

        @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$", message = "Contact number looks invalid.")
        String contactNumber
) {
}
