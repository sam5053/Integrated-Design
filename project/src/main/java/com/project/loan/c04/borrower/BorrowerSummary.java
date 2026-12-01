package com.project.loan.c04.borrower;

import java.math.BigDecimal;
import java.time.Instant;

/* 检索结果中的一行：一笔申请。一名贷款人可能有多笔申请，列表按申请展开。*/
public record BorrowerSummary(
        String applicationId,
        int applicationVersion,
        String maskedRealName,
        String maskedIdNumber,
        BigDecimal loanAmount,
        int loanTerm,
        String loanPurpose,
        String applicationStatus,
        Instant submittedAt,
        String riskLevel
) {

    public static BorrowerSummary from(ReviewApplication application,
                                       BorrowerIdentity identity,
                                       String riskLevel) {
        return new BorrowerSummary(
                application.applicationId(),
                application.applicationVersion(),
                identity == null ? null : Masking.realName(identity.realName()),
                identity == null ? null : Masking.idNumber(identity.idNumber()),
                application.loanAmount(),
                application.loanTerm(),
                application.loanPurpose(),
                application.applicationStatus(),
                application.submittedAt(),
                riskLevel
        );
    }
}
