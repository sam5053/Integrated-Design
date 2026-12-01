package com.project.loan.c04.borrower.dev;

import com.project.loan.c04.borrower.ApplicationQueryPort;
import com.project.loan.c04.borrower.MaterialView;
import com.project.loan.c04.borrower.PagedApplications;
import com.project.loan.c04.borrower.ProgressNode;
import com.project.loan.c04.borrower.ReviewApplication;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/*
 * C02 只读查询的本地实现，C02 交付后删除。
 *
 * 演示数据覆盖三种状态：有模型结果、模型结果缺失、已实名与未实名。
 * 分页在适配器内完成，和生产实现把分页下推到数据库保持同一语义。
 */
@Repository
public class DevApplicationQueryAdapter implements ApplicationQueryPort {

    private final Map<String, ReviewApplication> applications = new LinkedHashMap<>();

    public DevApplicationQueryAdapter() {
        add(new ReviewApplication(
                "app-1001", 3, "u-1001", "PENDING_REVIEW",
                new BigDecimal("50000.00"), 12, "装修",
                Instant.parse("2026-11-20T02:10:00Z"),
                List.of(new MaterialView(
                        "INCOME_PROOF", "近 6 个月工资流水",
                        Instant.parse("2026-11-20T02:05:00Z"))),
                List.of(
                        new ProgressNode("SUBMITTED", "CONFIRMED",
                                Instant.parse("2026-11-20T02:10:00Z")),
                        new ProgressNode("RISK_ASSESSED", "CONFIRMED",
                                Instant.parse("2026-11-20T02:20:00Z")))
        ));
        add(new ReviewApplication(
                "app-1002", 1, "u-1002", "PENDING_REVIEW",
                new BigDecimal("20000.00"), 6, "教育",
                Instant.parse("2026-11-19T08:30:00Z"),
                List.of(),
                List.of(new ProgressNode("SUBMITTED", "CONFIRMED",
                        Instant.parse("2026-11-19T08:30:00Z")))
        ));
        add(new ReviewApplication(
                "app-1003", 2, "u-1003", "PENDING_REVIEW",
                new BigDecimal("30000.00"), 9, "医疗",
                Instant.parse("2026-11-18T03:00:00Z"),
                List.of(),
                List.of(new ProgressNode("SUBMITTED", "CONFIRMED",
                        Instant.parse("2026-11-18T03:00:00Z")))
        ));
    }

    private void add(ReviewApplication application) {
        applications.put(application.applicationId(), application);
    }

    @Override
    public ReviewApplication getApplication(String applicationId) {
        return applications.get(applicationId);
    }

    @Override
    public List<ReviewApplication> getApplications(
            Collection<String> applicationIds) {
        List<ReviewApplication> result = new ArrayList<>();
        for (String applicationId : applicationIds) {
            ReviewApplication application = applications.get(applicationId);
            if (application != null) {
                result.add(application);
            }
        }
        return result;
    }

    @Override
    public PagedApplications searchApplications(Collection<String> userIds,
                                                int pageNo,
                                                int pageSize) {
        List<ReviewApplication> matched = applications.values().stream()
                .filter(application -> userIds.contains(application.userId()))
                .sorted(Comparator.comparing(ReviewApplication::submittedAt)
                        .reversed())
                .toList();

        int from = Math.min((pageNo - 1) * pageSize, matched.size());
        int to = Math.min(from + pageSize, matched.size());
        return new PagedApplications(matched.size(), matched.subList(from, to));
    }
}
