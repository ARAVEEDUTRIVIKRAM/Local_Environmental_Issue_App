package com.environment.service;
import com.environment.dto.IssueResponse;
import com.environment.model.IssueStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
@Service
@RequiredArgsConstructor
public class OfficialService {
    private final IssueService issueService;
    public IssueResponse updateIssue(IssueStatus status, Long id, String username) {
        return issueService.updateStatus(id, status, username);
    }
}
