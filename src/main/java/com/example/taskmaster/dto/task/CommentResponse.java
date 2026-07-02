package com.example.taskmaster.dto.task;

import java.time.LocalDateTime;

public record CommentResponse(Long id, Long taskId, Long parentCommentId, Long authorId, String authorName,
        String content, LocalDateTime createdAt, LocalDateTime updatedAt) {
}