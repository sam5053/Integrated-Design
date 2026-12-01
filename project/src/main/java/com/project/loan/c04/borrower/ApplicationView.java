package com.project.loan.c04.borrower;

import java.math.BigDecimal;
import java.time.Instant;

/* 详情中的申请摘要。不含 userId，材料与进度分开返回。*/
public record ApplicationView(
        String applicationId,
        int applicationVersion,
        String applicationStatus,
        BigDecimal loanAmount,
        int loanTerm,
        String loanPurpose,
        Instant submittedAt
) {

    public static ApplicationView from(ReviewApplication application) {
        return new ApplicationView(
                application.applicationId(),
                application.applicationVersion(),
                application.applicationStatus(),
                application.loanAmount(),
                application.loanTerm(),
                application.loanPurpose(),
                application.submittedAt()
        );
    }
}
