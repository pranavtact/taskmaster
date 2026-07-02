package com.example.taskmaster.dto.task;

import java.time.LocalDateTime;

public record AttachmentResponse(Long id, Long taskId, Long uploadedById, String uploadedByName, String fileName,
        String storageUrl, Long fileSize, String contentType, LocalDateTime createdAt, LocalDateTime updatedAt) {
}