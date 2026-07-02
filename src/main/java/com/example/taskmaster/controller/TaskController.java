package com.example.taskmaster.controller;

import com.example.taskmaster.dto.task.AssignTaskRequest;
import com.example.taskmaster.dto.task.AttachmentResponse;
import com.example.taskmaster.dto.task.CommentResponse;
import com.example.taskmaster.dto.task.CreateAttachmentRequest;
import com.example.taskmaster.dto.task.CreateCommentRequest;
import com.example.taskmaster.dto.task.CreateTaskRequest;
import com.example.taskmaster.dto.task.TaskDetailResponse;
import com.example.taskmaster.dto.task.TaskResponse;
import com.example.taskmaster.dto.task.TaskSearchRequest;
import com.example.taskmaster.dto.task.UpdateTaskRequest;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.example.taskmaster.security.UserPrincipal;
import com.example.taskmaster.service.TaskService;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long projectId, @Valid @RequestBody CreateTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(principal, projectId, request));
    }

    @GetMapping("/api/projects/{projectId}/tasks")
    public ResponseEntity<Page<TaskResponse>> listTasks(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {
        return ResponseEntity.ok(taskService.listTasks(principal, projectId,
                new TaskSearchRequest(status, priority, assigneeId, search, page, size, sortBy, sortDirection)));
    }

    @GetMapping("/api/tasks/{taskId}")
    public ResponseEntity<TaskDetailResponse> getTask(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTask(principal, taskId));
    }

    @PutMapping("/api/tasks/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId, @Valid @RequestBody UpdateTaskRequest request) {
        return ResponseEntity.ok(taskService.updateTask(principal, taskId, request));
    }

    @PatchMapping("/api/tasks/{taskId}/assign")
    public ResponseEntity<TaskResponse> assignTask(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId, @Valid @RequestBody AssignTaskRequest request) {
        return ResponseEntity.ok(taskService.assignTask(principal, taskId, request));
    }

    @PostMapping("/api/tasks/{taskId}/comments")
    public ResponseEntity<CommentResponse> addComment(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId, @Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.addComment(principal, taskId, request));
    }

    @PostMapping("/api/tasks/{taskId}/attachments")
    public ResponseEntity<AttachmentResponse> registerAttachment(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId, @Valid @RequestBody CreateAttachmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.registerAttachment(principal, taskId, request));
    }

    @DeleteMapping("/api/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId) {
        taskService.deleteTask(principal, taskId);
        return ResponseEntity.noContent().build();
    }
}