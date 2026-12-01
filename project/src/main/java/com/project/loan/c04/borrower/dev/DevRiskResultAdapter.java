package com.project.loan.c04.borrower.dev;

import com.project.loan.c04.borrower.RiskExplanation;
import com.project.loan.c04.borrower.RiskResultQueryPort;
import com.project.loan.c04.borrower.RiskResultView;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/*
 * C03 模型结果查询的本地实现，C03 交付后删除。
 *
 * app-1003 故意没有模型结果，用于验证“模型不可用仍能打开详情”。
 */
@Repository
public class DevRiskResultAdapter implements RiskResultQueryPort {

    private final Map<String, RiskResultView> results = new LinkedHashMap<>();

    public DevRiskResultAdapter() {
        results.put("app-1001", new RiskResultView(
                "risk-1001",
                "MEDIUM",
                68,
                List.of("DEBT_RATIO_HIGH"),
                "负债收入比偏高，建议人工复核",
                "mock-v1",
                Instant.parse("2026-11-20T02:20:00Z")
        ));
        results.put("app-1002", new RiskResultView(
                "risk-1002",
                "LOW",
                22,
                List.of(),
                "收入稳定，历史还款正常",
                "mock-v1",
                Instant.parse("2026-11-19T08:40:00Z")
        ));
    }

    @Override
    public RiskResultView findLatestValid(
            String applicationId,
            int applicationVersion) {
        return results.get(applicationId);
    }

    @Override
    public RiskExplanation explain(String riskAssessmentId, String role) {
        for (RiskResultView result : results.values()) {
            if (result.riskAssessmentId().equals(riskAssessmentId)) {
                return new RiskExplanation(
                        result.explanation(),
                        result.reasonCodes()
                );
            }
        }
        return null;
    }
}
