package com.environment.controller;
import com.environment.dto.IssueResponse;
import com.environment.model.IssueStatus;
import com.environment.service.OfficialService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/official")
@RequiredArgsConstructor
@PreAuthorize("hasRole('OFFICIAL')")
public class OfficialController {
    private final OfficialService service;
    @PutMapping("/issues/{id}/status")
    public IssueResponse updateIssue(@PathVariable Long id, @RequestParam IssueStatus status, Authentication auth) {
        return service.updateIssue(status, id, auth.getName());
    }
}
