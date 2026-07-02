package com.example.taskmaster.controller;

import com.example.taskmaster.dto.project.AddProjectMemberRequest;
import com.example.taskmaster.dto.project.CreateProjectRequest;
import com.example.taskmaster.dto.project.ProjectResponse;
import com.example.taskmaster.security.UserPrincipal;
import com.example.taskmaster.service.ProjectService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.createProject(principal, request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> listProjects(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(projectService.listVisibleProjects(principal));
    }

    @PostMapping("/{projectId}/members")
    public ResponseEntity<ProjectResponse> addMember(@AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long projectId, @Valid @RequestBody AddProjectMemberRequest request) {
        return ResponseEntity.ok(projectService.addMember(principal, projectId, request));
    }
}