package com.environment.controller;
import com.environment.dto.IssueStats;
import com.environment.service.IssueAnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnalyticsController {
    private final IssueAnalyticsService analytics;
    @GetMapping("/stats")
    public IssueStats stats() { return analytics.stats(); }
}
