package com.axity.vehiclerental.exception;

import java.time.Instant;
import java.util.List;

/** Formato único de error de la API. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> details) {

    public record FieldError(String field, String message) {
    }

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, List.of());
    }

    public static ApiError of(int status, String error, String message, String path,
                              List<FieldError> details) {
        return new ApiError(Instant.now(), status, error, message, path, details);
    }
}
