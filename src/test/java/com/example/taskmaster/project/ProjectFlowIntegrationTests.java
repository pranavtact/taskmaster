package com.example.taskmaster.project;

import com.example.taskmaster.dto.auth.AuthResponse;
import com.example.taskmaster.dto.auth.LoginRequest;
import com.example.taskmaster.dto.auth.RegisterRequest;
import com.example.taskmaster.dto.project.AddProjectMemberRequest;
import com.example.taskmaster.dto.project.CreateProjectRequest;
import com.example.taskmaster.dto.project.ProjectResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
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
class ProjectFlowIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void ownerCanCreateProjectInviteMemberAndListVisibleProjects() throws Exception {
        String ownerEmail = "project-owner@example.com";
        String memberEmail = "project-member@example.com";

        String ownerToken = registerAndLogin(ownerEmail, "Project Owner");
        String memberToken = registerAndLogin(memberEmail, "Project Member");

        ProjectResponse createdProject = createProject(ownerToken, "Launch Project", "Phase 3 project flow");
        assertThat(createdProject.name()).isEqualTo("Launch Project");
        assertThat(createdProject.ownerEmail()).isEqualTo(ownerEmail);

        List<ProjectResponse> ownerProjects = listProjects(ownerToken);
        assertThat(ownerProjects).hasSize(1);

        ProjectResponse afterInvite = addMember(ownerToken, createdProject.id(), memberEmail);
        assertThat(afterInvite.id()).isEqualTo(createdProject.id());

        List<ProjectResponse> memberProjects = listProjects(memberToken);
        assertThat(memberProjects).extracting(ProjectResponse::id).contains(createdProject.id());
    }

    @Test
    void nonOwnerCannotAddProjectMember() throws Exception {
        String ownerToken = registerAndLogin("phase3-owner@example.com", "Owner");
        String memberToken = registerAndLogin("phase3-member@example.com", "Member");

        ProjectResponse project = createProject(ownerToken, "Controlled Project", null);

        mockMvc.perform(post("/api/projects/{projectId}/members", project.id())
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddProjectMemberRequest("someone@example.com"))))
                .andExpect(status().isForbidden());
    }

    private String registerAndLogin(String email, String name) throws Exception {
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
        return objectMapper.readValue(response, AuthResponse.class).token();
    }

    private ProjectResponse createProject(String token, String name, String description) throws Exception {
        String response = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProjectRequest(name, description))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, ProjectResponse.class);
    }

    private ProjectResponse addMember(String token, Long projectId, String email) throws Exception {
        String response = mockMvc.perform(post("/api/projects/{projectId}/members", projectId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AddProjectMemberRequest(email))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, ProjectResponse.class);
    }

    private List<ProjectResponse> listProjects(String token) throws Exception {
        String response = mockMvc.perform(get("/api/projects")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, new TypeReference<List<ProjectResponse>>() {
        });
    }
}