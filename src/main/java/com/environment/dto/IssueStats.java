package com.environment.dto;
import java.util.List;
public record IssueStats(long total, List<StatusCount> statuses, List<MonthlyCount> months) {
    public record StatusCount(String name, long value) {}
    public record MonthlyCount(String date, long count) {}
}
