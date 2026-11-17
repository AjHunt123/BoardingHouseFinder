package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** availableSlots is optional: when missing it defaults to totalSlots (new room) or stays unchanged (update). */
public record RoomRequest(
        @NotNull RoomType roomType,
        @NotBlank @Size(max = 100) String label,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) Double monthlyPrice,
        @NotNull @Min(1) @Max(200) Integer totalSlots,
        @Min(0) @Max(200) Integer availableSlots
) {
}
