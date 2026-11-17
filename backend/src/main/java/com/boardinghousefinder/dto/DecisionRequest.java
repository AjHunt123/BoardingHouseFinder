package com.boardinghousefinder.dto;

import jakarta.validation.constraints.Size;

/** Optional note a landlord can attach when declining. */
public record DecisionRequest(@Size(max = 500) String note) {
}
