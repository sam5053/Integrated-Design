package com.project.loan.c02.loanapplication;

import jakarta.validation.constraints.NotBlank;

/*贷款申请列表 REST 请求。*/
public record LoanApplicationListRequest(
        @NotBlank(message = "账户ID不能为空")
        String accountId
) {

    ListLoanApplicationsCommand toCommand() {
        return new ListLoanApplicationsCommand(accountId);
    }
}
