package com.example.taskmaster.service;

import com.example.taskmaster.dto.user.ProfileResponse;
import com.example.taskmaster.dto.user.UpdateProfileRequest;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.exception.ConflictException;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.repository.UserRepository;
import com.example.taskmaster.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UserPrincipal principal) {
        return toProfileResponse(loadCurrentUser(principal));
    }

    @Transactional
    public ProfileResponse updateProfile(UserPrincipal principal, UpdateProfileRequest request) {
        User user = loadCurrentUser(principal);
        String normalizedEmail = request.email().trim().toLowerCase();
        if (!user.getEmail().equalsIgnoreCase(normalizedEmail) && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A user with that email already exists");
        }
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        user = userRepository.save(user);
        return toProfileResponse(user);
    }

    private User loadCurrentUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private ProfileResponse toProfileResponse(User user) {
        return new ProfileResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getStatus(),
                user.getCreatedAt(), user.getUpdatedAt());
    }
}