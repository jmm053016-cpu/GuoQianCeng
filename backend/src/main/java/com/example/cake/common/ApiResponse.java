package com.example.cake.common;

import java.time.Instant;

public record ApiResponse<T>(String code, String message, T data, String requestId, Instant timestamp) {
    public static <T> ApiResponse<T> success(T data, String requestId) {
        return new ApiResponse<>("OK", "success", data, requestId, Instant.now());
    }
}
