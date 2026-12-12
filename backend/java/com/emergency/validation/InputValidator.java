package com.emergency.validation;

import com.emergency.exception.ValidationException;
import java.util.regex.Pattern;

/**
 * Centralized boundary validation for domain inputs matching physical database constraints.
 */
public final class InputValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@gmail\\.com$");

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9]{11}$");

    private InputValidator() {
    }

    public static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String optionalTrimmed(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String requirePhone(String phone, String fieldName) {
        String trimmed = requireNonBlank(phone, fieldName, 25);
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " must be exactly 11 numeric digits (e.g. 01712345678).");
        }
        return trimmed;
    }

    public static String optionalPhone(String phone, String fieldName) {
        String trimmed = optionalTrimmed(phone, fieldName, 25);
        if (trimmed != null && !PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " must be exactly 11 numeric digits (e.g. 01712345678).");
        }
        return trimmed;
    }

    public static String requireEmail(String email, String fieldName) {
        String trimmed = requireNonBlank(email, fieldName, 160).toLowerCase();
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " must be a valid @gmail.com address (e.g. name@gmail.com).");
        }
        return trimmed;
    }

    public static String optionalEmail(String email, String fieldName) {
        String trimmed = optionalTrimmed(email, fieldName, 160);
        if (trimmed == null) {
            return null;
        }
        String normalized = trimmed.toLowerCase();
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException(fieldName + " must be a valid @gmail.com address (e.g. name@gmail.com).");
        }
        return normalized;
    }

    public static String requirePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        if (password.length() > 128) {
            throw new ValidationException("Password must not exceed 128 characters.");
        }
        return password;
    }

    public static int requireSeverity(int severityLevel) {
        if (severityLevel < 1 || severityLevel > 5) {
            throw new ValidationException("Severity level must be between 1 and 5.");
        }
        return severityLevel;
    }

    public static Integer optionalAge(Integer age) {
        if (age == null) {
            return null;
        }
        if (age < 0 || age > 130) {
            throw new ValidationException("Patient age must be between 0 and 130.");
        }
        return age;
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value;
    }
}
