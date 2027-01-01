package com.environment.dto;
import com.environment.model.IssueStatus;
import com.environment.model.IssueStatusHistory;
import java.time.Instant;
public record IssueHistoryResponse(IssueStatus fromStatus, IssueStatus toStatus, Instant changedAt) {
    public static IssueHistoryResponse from(IssueStatusHistory h) {
        return new IssueHistoryResponse(h.getFromStatus(), h.getToStatus(), h.getChangedAt());
    }
}
