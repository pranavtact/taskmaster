package com.example.taskmaster.service;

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
import com.example.taskmaster.entity.Attachment;
import com.example.taskmaster.entity.Comment;
import com.example.taskmaster.entity.Project;
import com.example.taskmaster.entity.ProjectMember;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.exception.BadRequestException;
import com.example.taskmaster.exception.ConflictException;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.repository.AttachmentRepository;
import com.example.taskmaster.repository.CommentRepository;
import com.example.taskmaster.repository.ProjectMemberRepository;
import com.example.taskmaster.repository.ProjectRepository;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.repository.UserRepository;
import com.example.taskmaster.security.UserPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final AttachmentRepository attachmentRepository;

    public TaskService(TaskRepository taskRepository, ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository, UserRepository userRepository,
            CommentRepository commentRepository, AttachmentRepository attachmentRepository) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.attachmentRepository = attachmentRepository;
    }

    @Transactional
    public TaskResponse createTask(UserPrincipal principal, Long projectId, CreateTaskRequest request) {
        Project project = loadAccessibleProject(projectId, principal);
        User assignee = resolveAssignee(project, request.assigneeId());

        Task task = new Task();
        task.setProject(project);
        task.setAssignee(assignee);
        task.setTitle(request.title().trim());
        task.setDescription(normalizeNullableText(request.description()));
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        task = taskRepository.save(task);
        return toTaskResponse(task);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> listTasks(UserPrincipal principal, Long projectId, TaskSearchRequest request) {
        Project project = loadAccessibleProject(projectId, principal);
        Pageable pageable = PageRequest.of(Math.max(request.page(), 0), Math.max(request.size(), 1),
                buildSort(request.sortBy(), request.sortDirection()));
        Specification<Task> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("project"), project));
            if (request.status() != null) {
                predicates.add(cb.equal(root.get("status"), request.status()));
            }
            if (request.priority() != null) {
                predicates.add(cb.equal(root.get("priority"), request.priority()));
            }
            if (request.assigneeId() != null) {
                predicates.add(cb.equal(root.get("assignee").get("id"), request.assigneeId()));
            }
            if (request.search() != null && !request.search().isBlank()) {
                String likeValue = "%" + request.search().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), likeValue),
                        cb.like(cb.lower(root.get("description")), likeValue)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return taskRepository.findAll(specification, pageable).map(this::toTaskResponse);
    }

    @Transactional(readOnly = true)
    public TaskDetailResponse getTask(UserPrincipal principal, Long taskId) {
        Task task = loadTaskForPrincipal(taskId, principal);
        return toTaskDetailResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(UserPrincipal principal, Long taskId, UpdateTaskRequest request) {
        Task task = loadTaskForPrincipal(taskId, principal);
        task.setTitle(request.title().trim());
        task.setDescription(normalizeNullableText(request.description()));
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        task = taskRepository.save(task);
        return toTaskResponse(task);
    }

    @Transactional
    public TaskResponse assignTask(UserPrincipal principal, Long taskId, AssignTaskRequest request) {
        Task task = loadTaskForPrincipal(taskId, principal);
        User assignee = resolveAssignee(task.getProject(), request.assigneeId());
        task.setAssignee(assignee);
        task = taskRepository.save(task);
        return toTaskResponse(task);
    }

    @Transactional
    public CommentResponse addComment(UserPrincipal principal, Long taskId, CreateCommentRequest request) {
        Task task = loadTaskForPrincipal(taskId, principal);
        User author = loadCurrentUser(principal);
        Comment parentComment = resolveParentComment(task, request.parentCommentId());

        Comment comment = new Comment();
        comment.setTask(task);
        comment.setAuthor(author);
        comment.setParentComment(parentComment);
        comment.setContent(request.content().trim());
        comment = commentRepository.save(comment);
        return toCommentResponse(comment);
    }

    @Transactional
    public AttachmentResponse registerAttachment(UserPrincipal principal, Long taskId,
            CreateAttachmentRequest request) {
        Task task = loadTaskForPrincipal(taskId, principal);
        User uploader = loadCurrentUser(principal);

        Attachment attachment = new Attachment();
        attachment.setTask(task);
        attachment.setUploadedBy(uploader);
        attachment.setFileName(request.fileName().trim());
        attachment.setStorageUrl(request.storageUrl().trim());
        attachment.setFileSize(request.fileSize());
        attachment.setContentType(request.contentType().trim());
        attachment = attachmentRepository.save(attachment);
        return toAttachmentResponse(attachment);
    }

    @Transactional
    public void deleteTask(UserPrincipal principal, Long taskId) {
        Task task = loadTaskForPrincipal(taskId, principal);
        taskRepository.delete(task);
    }

    private Task loadTaskForPrincipal(Long taskId, UserPrincipal principal) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        ensureProjectAccess(task.getProject(), principal);
        return task;
    }

    private Project loadAccessibleProject(Long projectId, UserPrincipal principal) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        ensureProjectAccess(project, principal);
        return project;
    }

    private void ensureProjectAccess(Project project, UserPrincipal principal) {
        User currentUser = loadCurrentUser(principal);
        boolean hasAccess = project.getOwner().getId().equals(currentUser.getId())
                || projectMemberRepository.existsByProjectAndUser(project, currentUser);
        if (!hasAccess) {
            throw new AccessDeniedException("You do not have access to this project");
        }
    }

    private Comment resolveParentComment(Task task, Long parentCommentId) {
        if (parentCommentId == null) {
            return null;
        }
        Comment parentComment = commentRepository.findById(parentCommentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found"));
        if (!parentComment.getTask().getId().equals(task.getId())) {
            throw new BadRequestException("Parent comment must belong to the same task");
        }
        return parentComment;
    }

    private User resolveAssignee(Project project, Long assigneeId) {
        if (assigneeId == null) {
            return null;
        }
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignee not found"));
        if (!projectMemberRepository.existsByProjectAndUser(project, assignee)
                && !project.getOwner().getId().equals(assignee.getId())) {
            throw new ConflictException("Assignee must be a member of the same project");
        }
        return assignee;
    }

    private User loadCurrentUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private TaskResponse toTaskResponse(Task task) {
        User assignee = task.getAssignee();
        return new TaskResponse(task.getId(), task.getProject().getId(), task.getProject().getName(),
                assignee == null ? null : assignee.getId(), assignee == null ? null : assignee.getName(),
                task.getTitle(), task.getDescription(), task.getStatus(), task.getPriority(), task.getDueDate(),
                task.getCreatedAt(), task.getUpdatedAt());
    }

    private TaskDetailResponse toTaskDetailResponse(Task task) {
        User assignee = task.getAssignee();
        return new TaskDetailResponse(task.getId(), task.getProject().getId(), task.getProject().getName(),
                assignee == null ? null : assignee.getId(), assignee == null ? null : assignee.getName(),
                task.getTitle(), task.getDescription(), task.getStatus(), task.getPriority(), task.getDueDate(),
                task.getCreatedAt(), task.getUpdatedAt(), commentRepository.findByTaskOrderByCreatedAtAsc(task).stream()
                        .map(this::toCommentResponse).toList(), attachmentRepository.findByTaskOrderByCreatedAtAsc(task)
                        .stream().map(this::toAttachmentResponse).toList());
    }

    private CommentResponse toCommentResponse(Comment comment) {
        User author = comment.getAuthor();
        return new CommentResponse(comment.getId(), comment.getTask().getId(),
                comment.getParentComment() == null ? null : comment.getParentComment().getId(), author.getId(),
                author.getName(), comment.getContent(), comment.getCreatedAt(), comment.getUpdatedAt());
    }

    private AttachmentResponse toAttachmentResponse(Attachment attachment) {
        User uploader = attachment.getUploadedBy();
        return new AttachmentResponse(attachment.getId(), attachment.getTask().getId(), uploader.getId(),
                uploader.getName(), attachment.getFileName(), attachment.getStorageUrl(), attachment.getFileSize(),
                attachment.getContentType(), attachment.getCreatedAt(), attachment.getUpdatedAt());
    }

    private String normalizeNullableText(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Sort buildSort(String sortBy, String sortDirection) {
        String property = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy.trim();
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        if (!List.of("createdAt", "dueDate", "updatedAt", "title", "status", "priority").contains(property)) {
            property = "createdAt";
        }
        return Sort.by(direction, property);
    }
}