package com.environment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IssueAiRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 5000) String description) {}
