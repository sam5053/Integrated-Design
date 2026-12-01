package com.project.loan.c04.borrower;

import java.time.Instant;
import java.util.List;

/* C03 的最新有效模型结果。模型不可用时查询返回 null，用 null 表达缺失。*/
public record RiskResultView(
        String riskAssessmentId,
        String riskLevel,
        Integer score,
        List<String> reasonCodes,
        String explanation,
        String modelVersion,
        Instant assessedAt
) {

    public RiskResultView {
        reasonCodes = reasonCodes == null ? List.of() : List.copyOf(reasonCodes);
    }
}
