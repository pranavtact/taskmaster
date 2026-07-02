package com.example.taskmaster.dto.task;

import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;

public record TaskSearchRequest(TaskStatus status, TaskPriority priority, Long assigneeId, String search,
        int page, int size, String sortBy, String sortDirection) {
}