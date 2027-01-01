package com.environment.dto;
import org.springframework.data.domain.Page;
import java.util.List;
public record IssuePage(List<IssueResponse> content, int page, int size, long totalElements, int totalPages) {
    public static IssuePage from(Page<IssueResponse> p) {
        return new IssuePage(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
}
