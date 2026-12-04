package com.project.loan.c02.loanapplication;

import java.util.List;

/*贷款申请列表结果。空列表表示当前账户没有申请。*/
public record LoanApplicationListResult(
        LoanApplicationQueryStatus status,
        List<LoanApplicationSummary> applications
) {

    public LoanApplicationListResult {
        applications = applications == null
                ? List.of()
                : List.copyOf(applications);
    }

    public static LoanApplicationListResult success(
            List<LoanApplicationSummary> applications) {
        return new LoanApplicationListResult(
                LoanApplicationQueryStatus.SUCCESS,
                applications
        );
    }

    public static LoanApplicationListResult failure(
            LoanApplicationQueryStatus status) {
        return new LoanApplicationListResult(status, List.of());
    }
}
