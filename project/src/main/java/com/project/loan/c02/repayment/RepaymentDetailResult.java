package com.project.loan.c02.repayment;

import java.math.BigDecimal;
import java.time.Instant;

/*还款细则查询结果，失败时所有业务字段为 null。*/
public record RepaymentDetailResult(
        RepaymentDetailStatus status,
        BigDecimal loanAmount,
        String bankName,
        String maskedCardNumber,
        Instant applicationDate,
        Integer remainingPeriods
) {

    public static RepaymentDetailResult success(
            RepaymentDetailView detail) {
        return new RepaymentDetailResult(
                RepaymentDetailStatus.SUCCESS,
                detail.loanAmount(),
                detail.bankName(),
                detail.maskedCardNumber(),
                detail.applicationDate(),
                detail.remainingPeriods()
        );
    }

    public static RepaymentDetailResult failure(
            RepaymentDetailStatus status) {
        return new RepaymentDetailResult(
                status,
                null,
                null,
                null,
                null,
                null
        );
    }
}
