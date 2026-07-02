package com.example.taskmaster.web;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(boolean success, String message, ErrorDetails error, Instant timestamp, String path) {

    public static ApiErrorResponse of(String code, String message, String path) {
        return new ApiErrorResponse(false, message, new ErrorDetails(code, List.of()), Instant.now(), path);
    }

    public static ApiErrorResponse of(String code, String message, List<FieldErrorDetail> details, String path) {
        return new ApiErrorResponse(false, message, new ErrorDetails(code, details), Instant.now(), path);
    }

    public record ErrorDetails(String code, List<FieldErrorDetail> details) {
    }

    public record FieldErrorDetail(String field, String message) {
    }
}