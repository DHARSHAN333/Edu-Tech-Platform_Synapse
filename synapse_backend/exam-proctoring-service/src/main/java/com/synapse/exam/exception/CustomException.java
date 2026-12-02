package com.synapse.exam.exception;

import lombok.Getter;

@Getter
public class CustomException extends RuntimeException {
    private final org.springframework.http.HttpStatus status;
    private final String errorCode;

    public CustomException(String message, org.springframework.http.HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public static CustomException notFound(String m) {
        return new CustomException(m, org.springframework.http.HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND);
    }

    public static CustomException conflict(String m) {
        return new CustomException(m, org.springframework.http.HttpStatus.CONFLICT, ErrorCode.CONFLICT);
    }

    public static CustomException badRequest(String m) {
        return new CustomException(m, org.springframework.http.HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR);
    }

    public static CustomException forbidden(String m) {
        return new CustomException(m, org.springframework.http.HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN);
    }
}
