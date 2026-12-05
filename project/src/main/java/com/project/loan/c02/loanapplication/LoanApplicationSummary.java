package com.project.loan.c02.loanapplication;

import java.math.BigDecimal;
import java.time.Instant;

/*贷款申请列表项，包含后续签署合同所需的稳定申请 ID。*/
public record LoanApplicationSummary(
        String applicationId,
        BigDecimal loanAmount,
        BigDecimal loanTerm,
        Instant applicationDate,
        String bankName,
        String maskedCardNumber,
        ApplicationStatus applicationStatus
) {
}
