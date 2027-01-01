package com.environment;

import com.environment.model.Role;
import com.environment.model.User;
import com.environment.repository.UserRepository;
import com.environment.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.demo.enabled=false")
@AutoConfigureMockMvc
@Transactional
class AccountAndAnalyticsTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtUtil jwt;
    @Autowired ObjectMapper json;

    private String token(Role role) {
        String name = "analytics-" + UUID.randomUUID();
        users.saveAndFlush(User.builder().username(name).password(encoder.encode(UUID.randomUUID().toString()))
            .role(role).fullName(name).email("").build());
        return "Bearer " + jwt.generateToken(name);
    }

    @Test void citizenRegistrationHashesPasswordAndIgnoresRole() throws Exception {
        String name = "registered-" + UUID.randomUUID();
        String password = UUID.randomUUID().toString();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("username", name, "password", password, "role", "ADMIN"))))
            .andExpect(status().isCreated());
        User user = users.findByUsername(name).orElseThrow();
        assertEquals(Role.CITIZEN, user.getRole());
        assertNotEquals(password, user.getPassword());
        assertTrue(encoder.matches(password, user.getPassword()));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("username", name, "password", password))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test void refusesShortPassword() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("username", "newcitizen", "password", "short"))))
            .andExpect(status().isBadRequest());
    }
    @Test void adminAnalyticsReturns12Months() throws Exception {
        mvc.perform(get("/api/admin/stats").header("Authorization", token(Role.ADMIN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").isNumber())
                .andExpect(jsonPath("$.statuses.length()").value(3))
                .andExpect(jsonPath("$.months.length()").value(12));
    }
    @Test void citizenCannotAccessAnalytics() throws Exception {
        mvc.perform(get("/api/admin/stats").header("Authorization", token(Role.CITIZEN)))
                .andExpect(status().isForbidden());
    }
    @Test void citizenCannotReadOperationalMetrics() throws Exception {
        mvc.perform(get("/actuator/metrics").header("Authorization", token(Role.CITIZEN)))
                .andExpect(status().isForbidden());
    }
}
