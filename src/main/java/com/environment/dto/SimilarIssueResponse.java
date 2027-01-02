package com.environment.dto;

import com.environment.model.IssueStatus;

/** Cosine similarity is a relevance score, not a probability of duplication. */
public record SimilarIssueResponse(Long id, String title, IssueStatus status, double similarity) {}
