package com.synapse.scheduling.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class CustomException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public CustomException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public static CustomException notFound(String message) {
        return new CustomException(message, HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND);
    }

    public static CustomException conflict(String message) {
        return new CustomException(message, HttpStatus.CONFLICT, ErrorCode.CONFLICT);
    }

    public static CustomException badRequest(String message) {
        return new CustomException(message, HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR);
    }

    public static CustomException forbidden(String message) {
        return new CustomException(message, HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN);
    }
}
