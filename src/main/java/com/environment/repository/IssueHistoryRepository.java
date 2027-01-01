package com.environment.repository;
import com.environment.model.IssueStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface IssueHistoryRepository extends JpaRepository<IssueStatusHistory, Long> {
    List<IssueStatusHistory> findByIssueIdOrderByChangedAtAscIdAsc(Long issueId);
}
