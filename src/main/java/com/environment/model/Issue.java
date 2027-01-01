package com.environment.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "issues")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Issue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    @Column(columnDefinition = "text")
    private String description;
    private String imagePath;
    private String location;
    @Enumerated(EnumType.STRING)
    private IssueStatus status;
    private Instant createdAt;
    private Long createdByUserId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    @Builder.Default
    private IssueCategory category = IssueCategory.OTHER;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private IssueSeverity severity = IssueSeverity.MEDIUM;
    @Column(length = 1000)
    private String suggestedAction;
    private Double latitude;
    private Double longitude;
    @Version
    private Long version;
}
