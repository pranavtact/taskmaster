package com.example.taskmaster.dto.project;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddProjectMemberRequest(
        @NotBlank @Email @Size(max = 191) String email) {
}