package com.example.taskmaster.service;

import com.example.taskmaster.dto.project.AddProjectMemberRequest;
import com.example.taskmaster.dto.project.CreateProjectRequest;
import com.example.taskmaster.dto.project.ProjectResponse;
import com.example.taskmaster.entity.Project;
import com.example.taskmaster.entity.ProjectMember;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.exception.ConflictException;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.repository.ProjectMemberRepository;
import com.example.taskmaster.repository.ProjectRepository;
import com.example.taskmaster.repository.UserRepository;
import com.example.taskmaster.security.UserPrincipal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository, ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProjectResponse createProject(UserPrincipal principal, CreateProjectRequest request) {
        User owner = loadCurrentUser(principal);

        Project project = new Project();
        project.setName(request.name().trim());
        project.setDescription(normalizeDescription(request.description()));
        project.setOwner(owner);
        project = projectRepository.save(project);

        addMemberInternal(project, owner, "OWNER");
        return toProjectResponse(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listVisibleProjects(UserPrincipal principal) {
        User currentUser = loadCurrentUser(principal);
        Map<Long, ProjectResponse> responses = new LinkedHashMap<>();
        projectRepository.findByOwner(currentUser).forEach(project -> responses.put(project.getId(), toProjectResponse(project)));
        projectRepository.findDistinctByMembers_User(currentUser)
                .forEach(project -> responses.putIfAbsent(project.getId(), toProjectResponse(project)));
        return List.copyOf(responses.values());
    }

    @Transactional
    public ProjectResponse addMember(UserPrincipal principal, Long projectId, AddProjectMemberRequest request) {
        Project project = loadProject(projectId);
        User currentUser = loadCurrentUser(principal);
        ensureOwner(project, currentUser);

        User member = userRepository.findByEmailIgnoreCase(request.email().trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found for email: " + request.email()));

        if (projectMemberRepository.existsByProjectAndUser(project, member)) {
            throw new ConflictException("User is already a member of this project");
        }

        addMemberInternal(project, member, "MEMBER");
        return toProjectResponse(project);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectForMember(Long projectId, UserPrincipal principal) {
        Project project = loadProject(projectId);
        User currentUser = loadCurrentUser(principal);
        if (!projectMemberRepository.existsByProjectAndUser(project, currentUser) && !project.getOwner().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have access to this project");
        }
        return toProjectResponse(project);
    }

    private User loadCurrentUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private Project loadProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private void ensureOwner(Project project, User currentUser) {
        if (!project.getOwner().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Only the project owner can add members");
        }
    }

    private ProjectMember addMemberInternal(Project project, User user, String role) {
        ProjectMember projectMember = new ProjectMember();
        projectMember.setProject(project);
        projectMember.setUser(user);
        projectMember.setRoleInProject(role);
        return projectMemberRepository.save(projectMember);
    }

    private ProjectResponse toProjectResponse(Project project) {
        return new ProjectResponse(project.getId(), project.getName(), project.getDescription(),
                project.getOwner().getId(), project.getOwner().getName(), project.getOwner().getEmail(),
                project.getCreatedAt(), project.getUpdatedAt());
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}