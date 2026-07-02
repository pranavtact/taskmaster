package com.example.taskmaster.task;

import com.example.taskmaster.dto.auth.AuthResponse;
import com.example.taskmaster.dto.auth.LoginRequest;
import com.example.taskmaster.dto.auth.RegisterRequest;
import com.example.taskmaster.dto.project.CreateProjectRequest;
import com.example.taskmaster.dto.project.ProjectResponse;
import com.example.taskmaster.dto.task.AssignTaskRequest;
import com.example.taskmaster.dto.task.CreateTaskRequest;
import com.example.taskmaster.dto.task.TaskDetailResponse;
import com.example.taskmaster.dto.task.TaskResponse;
import com.example.taskmaster.dto.task.UpdateTaskRequest;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskFlowIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void ownerCanManageProjectTasksWithFilteringAndAssignment() throws Exception {
        String ownerToken = registerAndLogin("task-owner@example.com", "Task Owner");
                AuthResponse assigneeAuth = registerAndLoginResponse("task-assignee@example.com", "Task Assignee");
                String assigneeToken = assigneeAuth.token();
                Long assigneeId = assigneeAuth.user().id();

        ProjectResponse project = createProject(ownerToken, "Task Project");

        inviteMember(ownerToken, project.id(), "task-assignee@example.com");

        TaskResponse created = createTask(ownerToken, project.id(), "Build API", "Initial description",
                TaskStatus.OPEN, TaskPriority.HIGH, LocalDate.now().plusDays(5), null);
        assertThat(created.title()).isEqualTo("Build API");

        TaskDetailResponse fetched = getTask(ownerToken, created.id());
        assertThat(fetched.id()).isEqualTo(created.id());

        TaskResponse updated = updateTask(ownerToken, created.id(), "Build API v2", "Updated", TaskStatus.IN_PROGRESS,
                TaskPriority.MEDIUM, LocalDate.now().plusDays(7));
        assertThat(updated.status()).isEqualTo(TaskStatus.IN_PROGRESS);

        TaskResponse assigned = assignTask(ownerToken, created.id(), assigneeId);
        assertThat(assigned.assigneeId()).isEqualTo(assigneeId);

        TaskResponse secondTask = createTask(ownerToken, project.id(), "Search target", "Needle content",
                TaskStatus.OPEN, TaskPriority.LOW, LocalDate.now().plusDays(3), assigneeId);

        Page<TaskResponse> searchResults = listTasks(ownerToken, project.id(), "needle", null, null, null, 0, 20,
                "createdAt", "desc");
        assertThat(searchResults.getContent()).extracting(TaskResponse::id).contains(secondTask.id());

        Page<TaskResponse> assignedResults = listTasks(ownerToken, project.id(), null, null, assigneeId, null, 0, 20,
                "dueDate", "asc");
        assertThat(assignedResults.getContent()).extracting(TaskResponse::id).contains(created.id(), secondTask.id());

        deleteTask(ownerToken, created.id());

        mockMvc.perform(get("/api/tasks/{taskId}", created.id())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/projects/{projectId}/tasks", project.id())
                        .header("Authorization", "Bearer " + assigneeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTaskRequest(
                                "Member task", "desc", TaskStatus.OPEN, TaskPriority.LOW,
                                LocalDate.now().plusDays(2), null))))
                .andExpect(status().isCreated());
    }

    @Test
    void nonMemberCannotAccessProjectTasks() throws Exception {
        String ownerToken = registerAndLogin("task-owner-2@example.com", "Task Owner 2");
        String outsiderToken = registerAndLogin("task-outsider@example.com", "Task Outsider");
        ProjectResponse project = createProject(ownerToken, "Restricted Project");

        mockMvc.perform(get("/api/projects/{projectId}/tasks", project.id())
                        .header("Authorization", "Bearer " + outsiderToken))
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
                        .content(objectMapper.writeValueAsString(new com.example.taskmaster.dto.project.AddProjectMemberRequest(email))))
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

        private TaskDetailResponse getTask(String token, Long taskId) throws Exception {
        String response = mockMvc.perform(get("/api/tasks/{taskId}", taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
                return objectMapper.readValue(response, TaskDetailResponse.class);
    }

    private TaskResponse updateTask(String token, Long taskId, String title, String description, TaskStatus status,
            TaskPriority priority, LocalDate dueDate) throws Exception {
        String response = mockMvc.perform(put("/api/tasks/{taskId}", taskId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateTaskRequest(title, description, status, priority,
                                dueDate))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, TaskResponse.class);
    }

    private TaskResponse assignTask(String token, Long taskId, Long assigneeId) throws Exception {
        String response = mockMvc.perform(patch("/api/tasks/{taskId}/assign", taskId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignTaskRequest(assigneeId))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, TaskResponse.class);
    }

    private Page<TaskResponse> listTasks(String token, Long projectId, String search, TaskStatus status,
            Long assigneeId, TaskPriority priority, int page, int size, String sortBy, String sortDirection) throws Exception {
        StringBuilder uri = new StringBuilder("/api/projects/").append(projectId).append("/tasks")
                .append("?page=").append(page)
                .append("&size=").append(size)
                .append("&sortBy=").append(sortBy)
                .append("&sortDirection=").append(sortDirection);
        if (search != null) {
            uri.append("&search=").append(search);
        }
        if (status != null) {
            uri.append("&status=").append(status);
        }
        if (priority != null) {
            uri.append("&priority=").append(priority);
        }
        if (assigneeId != null) {
            uri.append("&assigneeId=").append(assigneeId);
        }
        String response = mockMvc.perform(get(uri.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode root = objectMapper.readTree(response);
        List<TaskResponse> content = objectMapper.readerForListOf(TaskResponse.class)
                .readValue(root.get("content"));
        int totalElements = root.get("totalElements").asInt();
        return new PageImpl<>(content, PageRequest.of(page, size), totalElements);
    }

    private void deleteTask(String token, Long taskId) throws Exception {
        mockMvc.perform(delete("/api/tasks/{taskId}", taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }
}