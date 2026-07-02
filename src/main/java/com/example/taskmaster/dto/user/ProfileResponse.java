package com.example.taskmaster.dto.user;

import com.example.taskmaster.entity.UserRole;
import java.time.LocalDateTime;

public record ProfileResponse(Long id, String name, String email, UserRole role, String status,
        LocalDateTime createdAt, LocalDateTime updatedAt) {
}