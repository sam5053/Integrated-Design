package com.project.loan.c02.repayment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/*本月应还查询端口返回的只读计划行。*/
public record RepaymentDueView(
        String repaymentId,
        String applicationId,
        Instant applicationDate,
        LocalDate dueDate,
        BigDecimal dueThisMonth
) {
}
