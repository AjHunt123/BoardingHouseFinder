package com.boardinghousefinder.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** authorName is shortened (e.g. "Maria S.") to protect the student's privacy. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReviewResponse(String id, String boardingHouseId, String authorName, int rating,
                             String reviewText, Instant createdAt) {
}
