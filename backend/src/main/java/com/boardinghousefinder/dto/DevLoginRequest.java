package com.boardinghousefinder.dto;

import jakarta.validation.constraints.NotBlank;

public record DevLoginRequest(@NotBlank String email, @NotBlank String password) {
}
