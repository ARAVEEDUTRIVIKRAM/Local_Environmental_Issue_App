package com.environment.controller;
import com.environment.dto.*;
import com.environment.model.*;
import com.environment.service.IssueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/issues")
@RequiredArgsConstructor
public class IssueController {
    private final IssueService service;
    @GetMapping public List<IssueResponse> all() { return service.listRecent(); }
    @GetMapping("/page")
    public IssuePage page(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "12") int size,
                          @RequestParam(required = false) IssueStatus status,
                          @RequestParam(required = false) IssueCategory category,
                          @RequestParam(required = false) IssueSeverity severity,
                          @RequestParam(required = false) String search) {
        return service.page(page, size, status, category, severity, search);
    }
    @PostMapping
    public ResponseEntity<IssueResponse> create(@RequestBody @Valid CreateIssueRequest request, Authentication auth) {
        IssueResponse created = service.create(request, auth.getName());
        return ResponseEntity.created(URI.create("/api/issues/" + created.id())).body(created);
    }
    @GetMapping("/{id}") public IssueResponse get(@PathVariable Long id) { return service.get(id); }
    @GetMapping("/{id}/history")
    public List<IssueHistoryResponse> timeline(@PathVariable Long id) { return service.timeline(id); }
}
