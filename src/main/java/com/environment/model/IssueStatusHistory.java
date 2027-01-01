package com.environment.model;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "issue_status_history")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IssueStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long issueId;
    @Column(nullable = false)
    private Long changedByUserId;
    @Enumerated(EnumType.STRING)
    private IssueStatus fromStatus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IssueStatus toStatus;
    @Column(nullable = false)
    private Instant changedAt;
}
