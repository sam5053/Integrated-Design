package com.project.loan.c04.borrower;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/*
 * C02 提供的申请摘要。
 * applicationStatus 已是前端使用的代码值，中文枚举到代码的转换由 C02 适配器负责，
 * C04 不判断中文状态。
 */
public record ReviewApplication(
        String applicationId,
        int applicationVersion,
        String userId,
        String applicationStatus,
        BigDecimal loanAmount,
        int loanTerm,
        String loanPurpose,
        Instant submittedAt,
        List<MaterialView> materials,
        List<ProgressNode> progress
) {

    public ReviewApplication {
        materials = materials == null ? List.of() : List.copyOf(materials);
        progress = progress == null ? List.of() : List.copyOf(progress);
    }
}
