package com.environment.service;
import com.environment.dto.IssueStats;
import com.environment.model.IssueStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.*;

@Service
@RequiredArgsConstructor
public class IssueAnalyticsService {
    private final JdbcTemplate jdbc;
    @Transactional(readOnly = true)
    public IssueStats stats() {
        Map<String,Long> statusCounts = new LinkedHashMap<>();
        for (IssueStatus status : IssueStatus.values()) statusCounts.put(status.name(), 0L);
        jdbc.query("SELECT status, COUNT(*) AS n FROM issues GROUP BY status",
            (org.springframework.jdbc.core.RowCallbackHandler) rs -> {
                String status = rs.getString("status");
                if (status != null) statusCounts.put(status, rs.getLong("n"));
            });
        long total = statusCounts.values().stream().mapToLong(Long::longValue).sum();
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        Map<String,Long> months = new LinkedHashMap<>();
        for (int i=11; i>=0; i--) months.put(now.minusMonths(i).toString(), 0L);
        jdbc.query("""
            SELECT to_char(created_at AT TIME ZONE 'UTC', 'YYYY-MM') AS month, COUNT(*) AS n
            FROM issues
            WHERE created_at >= ((date_trunc('month', now() AT TIME ZONE 'UTC') - interval '11 months') AT TIME ZONE 'UTC')
              AND created_at < ((date_trunc('month', now() AT TIME ZONE 'UTC') + interval '1 month') AT TIME ZONE 'UTC')
            GROUP BY 1
            """, (org.springframework.jdbc.core.RowCallbackHandler) rs -> {
                String month = rs.getString("month");
                if (months.containsKey(month)) months.put(month, rs.getLong("n"));
            });
        return new IssueStats(total,
            statusCounts.entrySet().stream().map(e -> new IssueStats.StatusCount(e.getKey(),e.getValue())).toList(),
            months.entrySet().stream().map(e -> new IssueStats.MonthlyCount(e.getKey(),e.getValue())).toList());
    }
}
