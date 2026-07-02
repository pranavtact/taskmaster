package com.example.taskmaster.auth;

import com.example.taskmaster.dto.auth.AuthResponse;
import com.example.taskmaster.dto.auth.LoginRequest;
import com.example.taskmaster.dto.auth.RegisterRequest;
import com.example.taskmaster.dto.user.ProfileResponse;
import com.example.taskmaster.dto.user.UpdateProfileRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthFlowIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerLoginAndProfileLifecycleWorks() throws Exception {
        String email = "phase2-user@example.com";

        AuthResponse registerResponse = performRegister(email, "Phase Two User", "password123");
        assertThat(registerResponse.token()).isNotBlank();
        assertThat(registerResponse.user().email()).isEqualTo(email);

        AuthResponse loginResponse = performLogin(email, "password123");
        assertThat(loginResponse.token()).isNotBlank();

        String token = loginResponse.token();

        ProfileResponse profileResponse = readProfile(token);
        assertThat(profileResponse.email()).isEqualTo(email);

        ProfileResponse updatedProfile = updateProfile(token,
                new UpdateProfileRequest("Phase Two User Updated", "phase2-updated@example.com"));
        assertThat(updatedProfile.email()).isEqualTo("phase2-updated@example.com");

        ProfileResponse profileAfterUpdate = readProfile(token);
        assertThat(profileAfterUpdate.email()).isEqualTo("phase2-updated@example.com");
        assertThat(profileAfterUpdate.name()).isEqualTo("Phase Two User Updated");
    }

    private AuthResponse performRegister(String email, String name, String password) throws Exception {
        String content = objectMapper.writeValueAsString(new RegisterRequest(name, email, password));
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(content))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, AuthResponse.class);
    }

    private AuthResponse performLogin(String email, String password) throws Exception {
        String content = objectMapper.writeValueAsString(new LoginRequest(email, password));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(content))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, AuthResponse.class);
    }

    private ProfileResponse readProfile(String token) throws Exception {
        String response = mockMvc.perform(get("/api/users/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, ProfileResponse.class);
    }

    private ProfileResponse updateProfile(String token, UpdateProfileRequest request) throws Exception {
        String response = mockMvc.perform(put("/api/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readValue(response, ProfileResponse.class);
    }
}