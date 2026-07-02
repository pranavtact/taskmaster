package com.example.taskmaster.dto.task;

import jakarta.validation.constraints.NotNull;

public record AssignTaskRequest(@NotNull Long assigneeId) {
}