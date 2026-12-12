package com.emergency.exception;

/**
 * Base exception for domain, validation, security, and persistence failures.
 */
public class AppException extends RuntimeException {
    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
