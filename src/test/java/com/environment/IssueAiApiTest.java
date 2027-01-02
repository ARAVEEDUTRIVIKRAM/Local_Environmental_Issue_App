package com.environment;

import com.environment.model.Role;
import com.environment.model.User;
import com.environment.repository.UserRepository;
import com.environment.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"app.demo.enabled=false", "app.ai.enabled=false"})
@AutoConfigureMockMvc
@Transactional
class IssueAiApiTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired JwtUtil jwt;
    private String token() {
        String username = "ai-test-" + UUID.randomUUID();
        users.saveAndFlush(User.builder().username(username).password("not-used-for-jwt-test")
                .role(Role.CITIZEN).fullName("Test").email("").build());
        return "Bearer " + jwt.generateToken(username);
    }
    @Test void requiresAuthentication() throws Exception {
        mvc.perform(get("/api/issues/ai/availability")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/issues/ai/suggest").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Waste\",\"description\":\"At park\"}")).andExpect(status().isUnauthorized());
    }
    @Test void disabledAvailableStatusAndGracefulResponse() throws Exception {
        String auth = token();
        mvc.perform(get("/api/issues/ai/availability").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
        mvc.perform(post("/api/issues/ai/suggest").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Waste\",\"description\":\"At park\"}")).andExpect(status().isServiceUnavailable());
    }
    @Test void invalidInputRejectedBeforeAiCall() throws Exception {
        mvc.perform(post("/api/issues/ai/similar").header("Authorization", token()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"\",\"description\":\"At park\"}")).andExpect(status().isBadRequest());
    }
}
