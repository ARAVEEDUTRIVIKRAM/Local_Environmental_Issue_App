package com.environment.controller;

import com.environment.dto.IssueAiRequest;
import com.environment.dto.IssueAiSuggestion;
import com.environment.dto.SimilarIssueResponse;
import com.environment.service.IssueAiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/issues/ai")
@RequiredArgsConstructor
public class IssueAiController {
    private final IssueAiService service;

    @GetMapping("/availability")
    public Map<String, Boolean> availability() { return Map.of("enabled", service.isEnabled()); }

    @PostMapping("/suggest")
    public IssueAiSuggestion suggest(@Valid @RequestBody IssueAiRequest request) {
        return service.suggest(request);
    }

    @PostMapping("/similar")
    public List<SimilarIssueResponse> similar(@Valid @RequestBody IssueAiRequest request) {
        return service.similar(request);
    }
}
