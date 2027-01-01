package com.environment.controller;
import com.environment.dto.IssueResponse;
import com.environment.model.IssueStatus;
import com.environment.model.User;
import com.environment.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService service;
    @GetMapping("/users") public List<User> listUsers() { return service.listUsers(); }
    @GetMapping("/issues") public List<IssueResponse> allIssues() { return service.allIssues(); }
    @PutMapping("/issues/{id}/status")
    public IssueResponse updateStatus(@PathVariable Long id, @RequestParam IssueStatus status, Authentication auth) {
        return service.updateStatus(id, status, auth.getName());
    }
}
