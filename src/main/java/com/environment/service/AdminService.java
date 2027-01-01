package com.environment.service;
import com.environment.dto.IssueResponse;
import com.environment.model.IssueStatus;
import com.environment.model.User;
import com.environment.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
@Service
@RequiredArgsConstructor
public class AdminService {
    private final UserRepository userRepo;
    private final IssueService issueService;
    public List<User> listUsers() { return userRepo.findAll(); }
    public List<IssueResponse> allIssues() { return issueService.listRecent(); }
    public IssueResponse updateStatus(Long id, IssueStatus status, String username) {
        return issueService.updateStatus(id, status, username);
    }
}
