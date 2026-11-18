package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.ReportTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportRequest(
        @NotNull(message = "targetType is required: LISTING or REVIEW.") ReportTargetType targetType,
        @NotBlank String targetId,
        @NotBlank @Size(max = 255) String reason,
        @Size(max = 1500) String details
) {
}
