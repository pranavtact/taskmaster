package com.example.taskmaster.dto.project;

import java.time.LocalDateTime;

public record ProjectResponse(Long id, String name, String description, Long ownerId, String ownerName,
        String ownerEmail, LocalDateTime createdAt, LocalDateTime updatedAt) {
}