package com.example.taskmaster.dto.task;

import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record TaskDetailResponse(Long id, Long projectId, String projectName, Long assigneeId, String assigneeName,
        String title, String description, TaskStatus status, TaskPriority priority, LocalDate dueDate,
        LocalDateTime createdAt, LocalDateTime updatedAt, List<CommentResponse> comments,
        List<AttachmentResponse> attachments) {
}