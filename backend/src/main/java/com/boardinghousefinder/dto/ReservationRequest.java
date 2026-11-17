package com.boardinghousefinder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** moveInDate is optional, format 2026-12-01, and cannot be in the past. */
public record ReservationRequest(
        @NotBlank String listingId,
        @NotBlank String roomId,
        LocalDate moveInDate,
        @Size(max = 500) String message
) {
}
