package com.lockin.util;

import com.lockin.exception.ValidationException;

import java.math.BigDecimal;

public final class ValidationUtil {

    private ValidationUtil() {
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String required(String value, String field, int maxLength) {
        String normalized = trimToNull(value);
        if (normalized == null) {
            throw new ValidationException(field + " is required");
        }
        if (normalized.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters");
        }
        return normalized;
    }

    public static String optional(String value, String field, int maxLength) {
        String normalized = trimToNull(value);
        if (normalized != null && normalized.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters");
        }
        return normalized;
    }

    public static BigDecimal optionalPositive(BigDecimal value, String field) {
        if (value != null && value.signum() <= 0) {
            throw new ValidationException(field + " must be greater than zero");
        }
        return value;
    }

    public static BigDecimal optionalNonNegative(BigDecimal value, String field) {
        if (value != null && value.signum() < 0) {
            throw new ValidationException(field + " must not be negative");
        }
        return value;
    }

    public static Integer optionalIntInRange(Integer value, String field, int min, int max) {
        if (value != null && (value < min || value > max)) {
            throw new ValidationException(field + " must be between " + min + " and " + max);
        }
        return value;
    }

    public static int requiredIntInRange(Integer value, String field, int min, int max) {
        if (value == null) {
            throw new ValidationException(field + " is required");
        }
        return optionalIntInRange(value, field, min, max);
    }

    public static long requiredPositiveId(long value, String field) {
        if (value <= 0) {
            throw new ValidationException(field + " must be a positive number");
        }
        return value;
    }

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new ValidationException(message);
        }
    }
}
