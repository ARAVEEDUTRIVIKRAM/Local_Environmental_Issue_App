package com.environment;

import com.environment.model.Role;
import com.environment.model.User;
import com.environment.repository.UserRepository;
import com.environment.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.demo.enabled=false")
@AutoConfigureMockMvc
@Transactional
class IssueControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtUtil jwtUtil;
    private String citizenToken;
    private String adminToken;
    private String officialToken;

    @BeforeEach
    void setUp() {
        citizenToken = tokenFor(Role.CITIZEN);
        adminToken = tokenFor(Role.ADMIN);
        officialToken = tokenFor(Role.OFFICIAL);
    }

    private String tokenFor(Role role) {
        String username = "test-" + UUID.randomUUID();
        userRepository.saveAndFlush(User.builder()
                .username(username)
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .role(role)
                .fullName("Test account")
                .email(username + "@example.test")
                .build());
        return jwtUtil.generateToken(username);
    }

    @Test
    void rejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/issues"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsMalformedToken() throws Exception {
        mockMvc.perform(get("/api/issues").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void citizenCanReadIssues() throws Exception {
        mockMvc.perform(get("/api/issues").header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk());
    }

    @Test
    void citizenCannotReadAdminUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void officialCannotReadAdminUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + officialToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void citizenCannotChangeOfficialIssueStatus() throws Exception {
        mockMvc.perform(put("/api/official/issues/1/status")
                .param("status", "RESOLVED").header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanReadUsersWithoutPasswordHashes() throws Exception {
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("\"password\""))));
    }

    @Test
    void anonymousUserCannotUploadFiles() throws Exception {
        mockMvc.perform(multipart("/api/files/upload"))
                .andExpect(status().isUnauthorized());
    }
}
