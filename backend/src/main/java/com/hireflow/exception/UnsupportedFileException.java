package com.hireflow.exception;

import org.springframework.http.HttpStatus;

public class UnsupportedFileException extends ApiException {
    public UnsupportedFileException(String message) {
        super(HttpStatus.UNSUPPORTED_MEDIA_TYPE, message);
    }
}
