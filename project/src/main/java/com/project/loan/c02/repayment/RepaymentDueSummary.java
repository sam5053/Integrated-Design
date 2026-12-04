package com.project.loan.c02.repayment;

import java.math.BigDecimal;
import java.time.Instant;

/*本月应还列表项。*/
public record RepaymentDueSummary(
        String repaymentId,
        Instant applicationDate,
        BigDecimal dueThisMonth
) {
}
