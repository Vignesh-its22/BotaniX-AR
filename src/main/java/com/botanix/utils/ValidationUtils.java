package com.botanix.utils;

/**
 * Input validation helpers used across database DAOs, services, and Swing/JavaFX forms.
 */
public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    public static String normalizeMarkerCode(String markerCode) {
        String clean = requireNonBlank(markerCode, "Marker Code").toUpperCase();
        if (!clean.matches("[A-Z0-9\\-_]{3,24}")) {
            throw new IllegalArgumentException("Marker Code must be 3-24 characters using A-Z, 0-9, '-' or '_'.");
        }
        return clean;
    }

    public static String safeTrim(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }
}
