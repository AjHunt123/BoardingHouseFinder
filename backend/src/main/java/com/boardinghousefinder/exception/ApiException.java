package com.boardinghousefinder.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Base class for errors we want to report to the client with a specific HTTP status. */
@Getter
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
