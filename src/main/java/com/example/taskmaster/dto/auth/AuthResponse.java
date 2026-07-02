package com.example.taskmaster.dto.auth;

import com.example.taskmaster.dto.user.ProfileResponse;

public record AuthResponse(String token, String tokenType, long expiresInMillis, ProfileResponse user) {
}