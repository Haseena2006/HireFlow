package com.hireflow.exception;

import org.springframework.http.HttpStatus;

/** Base class for expected, client-facing errors. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
