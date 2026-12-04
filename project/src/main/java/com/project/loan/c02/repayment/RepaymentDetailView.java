package com.project.loan.c02.repayment;

import java.math.BigDecimal;
import java.time.Instant;

/*还款细则只读模型。*/
public record RepaymentDetailView(
        String repaymentId,
        String applicationId,
        BigDecimal loanAmount,
        String bankName,
        String maskedCardNumber,
        Instant applicationDate,
        int remainingPeriods
) {
}
