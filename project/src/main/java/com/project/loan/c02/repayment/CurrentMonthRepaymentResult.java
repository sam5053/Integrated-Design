package com.project.loan.c02.repayment;

import java.math.BigDecimal;
import java.util.List;

/*本月应还查询结果。*/
public record CurrentMonthRepaymentResult(
        RepaymentQueryStatus status,
        BigDecimal totalDueThisMonth,
        List<RepaymentDueSummary> repayments
) {

    public CurrentMonthRepaymentResult {
        totalDueThisMonth = totalDueThisMonth == null
                ? BigDecimal.ZERO.setScale(2)
                : totalDueThisMonth;
        repayments = repayments == null
                ? List.of()
                : List.copyOf(repayments);
    }

    public static CurrentMonthRepaymentResult success(
            BigDecimal totalDueThisMonth,
            List<RepaymentDueSummary> repayments) {
        return new CurrentMonthRepaymentResult(
                RepaymentQueryStatus.SUCCESS,
                totalDueThisMonth,
                repayments
        );
    }

    public static CurrentMonthRepaymentResult failure(
            RepaymentQueryStatus status) {
        return new CurrentMonthRepaymentResult(
                status,
                BigDecimal.ZERO.setScale(2),
                List.of()
        );
    }
}
