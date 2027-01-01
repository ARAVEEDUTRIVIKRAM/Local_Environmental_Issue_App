package com.environment.dto;
import com.environment.model.*;
import java.time.Instant;

public record IssueResponse(
        Long id, String title, String description, IssueCategory category, IssueSeverity severity,
        String suggestedAction, String location, Double latitude, Double longitude,
        String imagePath, IssueStatus status, Instant createdAt
) {
    public static IssueResponse from(Issue i) {
        return new IssueResponse(i.getId(), i.getTitle(), i.getDescription(), i.getCategory(),
                i.getSeverity(), i.getSuggestedAction(), i.getLocation(), i.getLatitude(),
                i.getLongitude(), i.getImagePath(), i.getStatus(), i.getCreatedAt());
    }
}
