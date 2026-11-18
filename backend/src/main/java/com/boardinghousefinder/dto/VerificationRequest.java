package com.boardinghousefinder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Links to photos of the landlord's ID and proof of ownership (https links, e.g. uploaded to Cloudinary). */
public record VerificationRequest(
        @NotBlank @Size(max = 500) @Pattern(regexp = "^https://\\S+$", message = "Must be an https:// link.")
        String idDocumentUrl,
        @Size(max = 500) @Pattern(regexp = "^https://\\S+$", message = "Must be an https:// link.")
        String ownershipDocumentUrl,
        @Size(max = 500) String notes
) {
}
