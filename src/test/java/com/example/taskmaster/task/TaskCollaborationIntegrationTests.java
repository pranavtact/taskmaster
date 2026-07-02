package com.example.taskmaster.task;

import com.example.taskmaster.dto.auth.AuthResponse;
import com.example.taskmaster.dto.auth.LoginRequest;
import com.example.taskmaster.dto.auth.RegisterRequest;
import com.example.taskmaster.dto.project.AddProjectMemberRequest;
import com.example.taskmaster.dto.project.CreateProjectRequest;
import com.example.taskmaster.dto.project.ProjectResponse;
import com.example.taskmaster.dto.task.AttachmentResponse;
import com.example.taskmaster.dto.task.CommentResponse;
import com.example.taskmaster.dto.task.CreateAttachmentRequest;
import com.example.taskmaster.dto.task.CreateCommentRequest;
import com.example.taskmaster.dto.task.CreateTaskRequest;
import com.example.taskmaster.dto.task.TaskDetailResponse;
import com.example.taskmaster.dto.task.TaskResponse;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskCollaborationIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void taskDetailIncludesCommentsAndAttachments() throws Exception {
        String ownerToken = registerAndLogin("collab-owner@example.com", "Collab Owner");
        AuthResponse memberAuth = registerAndLoginResponse("collab-member@example.com", "Collab Member");
        String memberToken = memberAuth.token();

        ProjectResponse project = createProject(ownerToken, "Collaboration Project");
        inviteMember(ownerToken, project.id(), "collab-member@example.com");

        TaskResponse task = createTask(ownerToken, project.id(), "Collaborate", "Task body", TaskStatus.OPEN,
                TaskPriority.MEDIUM, LocalDate.now().plusDays(2), null);

        CommentResponse rootComment = addComment(ownerToken, task.id(), "First comment", null);
        CommentResponse reply = addComment(memberToken, task.id(), "Reply comment", rootComment.id());

        AttachmentResponse attachment = registerAttachment(ownerToken, task.id(), "design.txt",
                "s3://bucket/design.txt", 128L, "text/plain");

        TaskDetailResponse detail = getTaskDetail(ownerToken, task.id());
        assertThat(detail.comments()).extracting(CommentResponse::id).containsExactly(rootComment.id(), reply.id());
        assertThat(detail.comments().get(1).parentCommentId()).isEqualTo(rootComment.id());
        assertThat(detail.attachments()).extracting(AttachmentResponse::id).containsExactly(attachment.id());
    }

    @Test
    void nonMemberCannotAddCommentsOrAttachments() throws Exception {
        String ownerToken = registerAndLogin("collab-owner-2@example.com", "Collab Owner 2");
        String outsiderToken = registerAndLogin("collab-outsider@example.com", "Collab Outsider");
        ProjectResponse project = createProject(ownerToken, "Restricted Collaboration");
        TaskResponse task = createTask(ownerToken, project.id(), "Restricted", null, TaskStatus.OPEN,
                TaskPriority.LOW, LocalDate.now().plusDays(1), null);

        mockMvc.perform(post("/api/tasks/{taskId}/comments", task.id())
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCommentRequest("No access", null))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/tasks/{taskId}/attachments", task.id())
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAttachmentRequest("file.txt",
                                "s3://bucket/file.txt", 10L, "text/plain"))))
                .andExpect(status().isForbidden());
    }

    private String registerAndLogin(String email, String name) throws Exception {
        return registerAndLoginResponse(email, name).token();
    }

    private AuthResponse registerAndLoginResponse(String email, String name) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(name, email, "password123"))))
                .andExpect(status().isCreated());
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "password123"))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, AuthResponse.class);
    }

    private ProjectResponse createProject(String token, String name) throws Exception {
        String response = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProjectRequest(name, null))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, ProjectResponse.class);
    }

    private void inviteMember(String token, Long projectId, String email) throws Exception {
        mockMvc.perform(post("/api/projects/{projectId}/members", projectId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddProjectMemberRequest(email))))
                .andExpect(status().isOk());
    }

    private TaskResponse createTask(String token, Long projectId, String title, String description, TaskStatus status,
            TaskPriority priority, LocalDate dueDate, Long assigneeId) throws Exception {
        String response = mockMvc.perform(post("/api/projects/{projectId}/tasks", projectId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTaskRequest(title, description, status, priority,
                                dueDate, assigneeId))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, TaskResponse.class);
    }

    private CommentResponse addComment(String token, Long taskId, String content, Long parentCommentId)
            throws Exception {
        String response = mockMvc.perform(post("/api/tasks/{taskId}/comments", taskId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCommentRequest(content, parentCommentId))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, CommentResponse.class);
    }

    private AttachmentResponse registerAttachment(String token, Long taskId, String fileName, String storageUrl,
            Long fileSize, String contentType) throws Exception {
        String response = mockMvc.perform(post("/api/tasks/{taskId}/attachments", taskId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAttachmentRequest(fileName, storageUrl, fileSize,
                                contentType))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, AttachmentResponse.class);
    }

    private TaskDetailResponse getTaskDetail(String token, Long taskId) throws Exception {
        String response = mockMvc.perform(get("/api/tasks/{taskId}", taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, TaskDetailResponse.class);
    }
}
