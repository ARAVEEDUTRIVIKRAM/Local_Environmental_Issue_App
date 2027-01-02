package com.environment.repository;
import com.environment.model.Issue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
public interface IssueRepository extends JpaRepository<Issue, Long>, JpaSpecificationExecutor<Issue> {
    List<Issue> findTop100ByOrderByCreatedAtDescIdDesc();
    List<Issue> findTop12ByOrderByCreatedAtDescIdDesc();
}
