package com.project.loan.c04.borrower;

import java.time.Instant;
import java.util.List;

/* 模型结果视图。available=false 时只有原因和版本，不补默认风险等级。*/
public record RiskView(
        boolean available,
        String riskAssessmentId,
        String riskLevel,
        Integer score,
        List<String> reasonCodes,
        String explanation,
        String modelVersion,
        Instant assessedAt,
        String unavailableReason
) {

    public RiskView {
        reasonCodes = reasonCodes == null ? List.of() : List.copyOf(reasonCodes);
    }

    public static RiskView available(RiskResultView result,
                                     String explanation,
                                     List<String> reasonCodes) {
        return new RiskView(
                true,
                result.riskAssessmentId(),
                result.riskLevel(),
                result.score(),
                reasonCodes,
                explanation,
                result.modelVersion(),
                result.assessedAt(),
                null
        );
    }

    public static RiskView unavailable(String reason, String modelVersion) {
        return new RiskView(
                false,
                null,
                null,
                null,
                List.of(),
                null,
                modelVersion,
                null,
                reason
        );
    }
}
