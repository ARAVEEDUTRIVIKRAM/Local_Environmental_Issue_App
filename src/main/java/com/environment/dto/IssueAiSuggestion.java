package com.environment.dto;

import com.environment.model.IssueCategory;
import com.environment.model.IssueSeverity;

public record IssueAiSuggestion(IssueCategory category, IssueSeverity severity, String suggestedAction) {}
