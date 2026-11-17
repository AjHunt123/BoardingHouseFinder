package com.boardinghousefinder.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Used to create or fully update a listing. At least 3 photos are required later, when submitting for approval. */
public record ListingRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 2000) String description,
        @NotBlank @Size(max = 255) String addressLine,
        @NotBlank @Size(max = 100) String city,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Size(max = 2000) String houseRules,
        @Size(max = 30) List<String> amenityIds,
        @Size(max = 10) List<@NotBlank @Size(max = 500)
                @Pattern(regexp = "^https://\\S+$", message = "Photo URLs must start with https://") String> photoUrls,
        @Min(50) @Max(5000) Integer geofenceRadiusM
) {
}
