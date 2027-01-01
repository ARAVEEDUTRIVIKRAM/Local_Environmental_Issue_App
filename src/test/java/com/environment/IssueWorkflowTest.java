package com.environment;

import com.environment.model.Role;
import com.environment.model.User;
import com.environment.repository.IssueRepository;
import com.environment.repository.UserRepository;
import com.environment.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.demo.enabled=false")
@AutoConfigureMockMvc
@Transactional
class IssueWorkflowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired IssueRepository issues;
    @Autowired JwtUtil jwt;
    @Autowired PasswordEncoder encoder;
    private User citizen, admin, official, other;

    @BeforeEach void accounts() {
        citizen = account(Role.CITIZEN);
        admin = account(Role.ADMIN);
        official = account(Role.OFFICIAL);
        other = account(Role.CITIZEN);
    }

    private User account(Role role) {
        String username = "workflow-" + UUID.randomUUID();
        return users.saveAndFlush(User.builder().username(username)
            .password(encoder.encode(UUID.randomUUID().toString())).role(role)
            .fullName("Test user").email(username + "@example.test").build());
    }
    private String token(User user) { return "Bearer " + jwt.generateToken(user.getUsername()); }
    private Map<String, Object> body(String title) {
        return Map.of("title", title, "description", "Waste dumped near the road",
            "category", "SANITATION", "severity", "HIGH", "latitude", 0.0, "longitude", 78.4);
    }
    private long create(String title) throws Exception {
        String result = mvc.perform(post("/api/issues").header("Authorization", token(citizen))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body(title))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(result).get("id").asLong();
    }

    @Test void createsIssueWithTrustedOwnerAndOpenStatus() throws Exception {
        var payload = new java.util.HashMap<>(body("Waste report"));
        payload.put("createdByUserId", other.getId());
        payload.put("status", "RESOLVED");
        String result = mvc.perform(post("/api/issues").header("Authorization", token(citizen))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.category").value("SANITATION"))
                .andExpect(jsonPath("$.latitude").value(0.0))
                .andReturn().getResponse().getContentAsString();
        assertEquals(citizen.getId(), issues.findById(json.readTree(result).get("id").asLong())
                .orElseThrow().getCreatedByUserId());
    }

    @Test void rejectsBlankTitle() throws Exception {
        mvc.perform(post("/api/issues").header("Authorization", token(citizen))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body(" "))))
                .andExpect(status().isBadRequest());
    }

    @Test void rejectsIncompleteCoordinates() throws Exception {
        var payload = new java.util.HashMap<>(body("Missing longitude"));
        payload.remove("longitude");
        mvc.perform(post("/api/issues").header("Authorization", token(citizen))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(payload)))
                .andExpect(status().isBadRequest());
    }

    @Test void paginationFiltersAndBounds() throws Exception {
        String title = "Pagination-" + UUID.randomUUID();
        long id = create(title);
        mvc.perform(get("/api/issues/page").param("search", title).param("category", "SANITATION")
                .param("size", "1").header("Authorization", token(citizen)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(1));
        mvc.perform(get("/api/issues/page").param("size", "101").header("Authorization", token(citizen)))
                .andExpect(status().isBadRequest());
    }

    @Test void missingIssueReturns404() throws Exception {
        mvc.perform(get("/api/issues/9223372036854775807").header("Authorization", token(citizen)))
                .andExpect(status().isNotFound());
    }

    @Test void rejectsSkippingWorkflowStep() throws Exception {
        long id = create("Skip workflow");
        mvc.perform(put("/api/admin/issues/{id}/status", id).param("status", "RESOLVED")
                .header("Authorization", token(admin))).andExpect(status().isConflict());
    }

    @Test void statusWorkflowRecordsAuditAndNotifiesOnlyOwner() throws Exception {
        long id = create("Workflow report");
        mvc.perform(put("/api/official/issues/{id}/status", id).param("status", "IN_PROGRESS")
                .header("Authorization", token(official))).andExpect(status().isOk());
        mvc.perform(put("/api/admin/issues/{id}/status", id).param("status", "RESOLVED")
                .header("Authorization", token(admin))).andExpect(status().isOk());
        // Repeat same transition: no duplicate history or notification.
        mvc.perform(put("/api/admin/issues/{id}/status", id).param("status", "RESOLVED")
                .header("Authorization", token(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/issues/{id}/history", id).header("Authorization", token(citizen)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].toStatus").value("RESOLVED"));
        String response = mvc.perform(get("/api/notifications").header("Authorization", token(citizen)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        long notification = json.readTree(response).get(0).get("id").asLong();
        mvc.perform(get("/api/notifications").header("Authorization", token(other)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(put("/api/notifications/{id}/read", notification).header("Authorization", token(citizen)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications").header("Authorization", token(citizen)))
                .andExpect(jsonPath("$[0].readFlag").value(true));
    }

    @Test void notificationReadCannotChangeAnotherUsersNotification() throws Exception {
        long id = create("Private notification");
        mvc.perform(put("/api/official/issues/{id}/status", id).param("status", "IN_PROGRESS")
                .header("Authorization", token(official))).andExpect(status().isOk());
        String response = mvc.perform(get("/api/notifications").header("Authorization", token(citizen)))
                .andReturn().getResponse().getContentAsString();
        long notification = json.readTree(response).get(0).get("id").asLong();
        mvc.perform(put("/api/notifications/{id}/read", notification).header("Authorization", token(other)))
                .andExpect(status().isNotFound());
    }
}
