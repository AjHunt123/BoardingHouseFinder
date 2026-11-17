package com.boardinghousefinder.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/** The one error format every endpoint uses. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String timestamp, int status, String error, String message,
                       String path, Map<String, String> fieldErrors) {
}
