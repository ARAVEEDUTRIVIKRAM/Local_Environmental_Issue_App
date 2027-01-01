package com.environment.service;

import com.environment.dto.*;
import com.environment.model.*;
import com.environment.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class IssueService {
    private final IssueRepository repo;
    private final IssueHistoryRepository history;
    private final CurrentUserService currentUser;
    private final UserRepository users;
    private final NotificationService notifications;

    @Transactional(readOnly = true)
    public List<IssueResponse> listRecent() {
        return repo.findTop100ByOrderByCreatedAtDescIdDesc().stream().map(IssueResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public IssuePage page(int page, int size, IssueStatus status, IssueCategory category,
                          IssueSeverity severity, String search) {
        if (page < 0 || page > 100000 || size < 1 || size > 100 || (search != null && search.length() > 100)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page, size or search");
        }
        Specification<Issue> filter = (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (status != null) conditions.add(cb.equal(root.get("status"), status));
            if (category != null) conditions.add(cb.equal(root.get("category"), category));
            if (severity != null) conditions.add(cb.equal(root.get("severity"), severity));
            if (search != null && !search.isBlank()) {
                String escaped = search.trim().toLowerCase(Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                conditions.add(cb.like(cb.lower(root.get("title")), "%" + escaped + "%", '!'));
            }
            return cb.and(conditions.toArray(Predicate[]::new));
        };
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return IssuePage.from(repo.findAll(filter, pageable).map(IssueResponse::from));
    }

    @Transactional
    public IssueResponse create(CreateIssueRequest request, String username) {
        Long ownerId = currentUser.idFor(username);
        String location = clean(request.location());
        if (location == null && request.latitude() != null) {
            location = request.latitude() + ", " + request.longitude();
        }
        Issue issue = repo.save(Issue.builder()
                .title(request.title().trim()).description(request.description().trim())
                .category(request.category()).severity(request.severity())
                .suggestedAction(clean(request.suggestedAction()))
                .location(location).latitude(request.latitude()).longitude(request.longitude())
                .imagePath(request.imagePath()).status(IssueStatus.OPEN)
                .createdAt(Instant.now()).createdByUserId(ownerId).build());
        record(issue, ownerId, null, IssueStatus.OPEN);
        return IssueResponse.from(issue);
    }

    @Transactional(readOnly = true)
    public IssueResponse get(Long id) { return IssueResponse.from(requireIssue(id)); }

    @Transactional(readOnly = true)
    public List<IssueHistoryResponse> timeline(Long id) {
        requireIssue(id);
        return history.findByIssueIdOrderByChangedAtAscIdAsc(id).stream()
                .map(IssueHistoryResponse::from).toList();
    }

    @Transactional
    public IssueResponse updateStatus(Long id, IssueStatus target, String username) {
        Issue issue = requireIssue(id);
        IssueStatus previous = issue.getStatus();
        if (target == previous) return IssueResponse.from(issue);
        boolean valid = (previous == IssueStatus.OPEN && target == IssueStatus.IN_PROGRESS)
                || (previous == IssueStatus.IN_PROGRESS && target == IssueStatus.RESOLVED);
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Status must follow OPEN, IN_PROGRESS, RESOLVED");
        }
        issue.setStatus(target);
        repo.saveAndFlush(issue);
        record(issue, currentUser.idFor(username), previous, target);
        Long ownerId = issue.getCreatedByUserId();
        if (ownerId != null && users.existsById(ownerId)) {
            notifications.create(ownerId, "Issue #" + id + " is now " + target.name().replace('_', ' '));
        }
        return IssueResponse.from(issue);
    }

    private Issue requireIssue(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue not found"));
    }
    private void record(Issue issue, Long actor, IssueStatus from, IssueStatus to) {
        history.save(IssueStatusHistory.builder().issueId(issue.getId()).changedByUserId(actor)
                .fromStatus(from).toStatus(to).changedAt(Instant.now()).build());
    }
    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
