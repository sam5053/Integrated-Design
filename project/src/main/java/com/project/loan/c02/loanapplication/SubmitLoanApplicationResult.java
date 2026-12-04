package com.project.loan.c02.loanapplication;

import java.time.Instant;

/*贷款申请提交结果。*/
public record SubmitLoanApplicationResult(
        LoanApplicationSubmitStatus status,
        String applicationId,
        Instant applicationDate,
        ApplicationStatus applicationStatus
) {

    public static SubmitLoanApplicationResult success(
            LoanApplication application) {
        return new SubmitLoanApplicationResult(
                LoanApplicationSubmitStatus.SUCCESS,
                application.getApplicationId(),
                application.getApplicationDate(),
                application.getApplicationStatus()
        );
    }

    public static SubmitLoanApplicationResult failure(
            LoanApplicationSubmitStatus status) {
        return new SubmitLoanApplicationResult(status, null, null, null);
    }
}
