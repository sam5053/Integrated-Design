package com.project.loan.c02.repayment;

import jakarta.validation.constraints.NotBlank;

/*本月应还 REST 请求。*/
public record CurrentMonthRepaymentRequest(
        @NotBlank(message = "账户ID不能为空")
        String accountId
) {

    CurrentMonthRepaymentCommand toCommand() {
        return new CurrentMonthRepaymentCommand(accountId);
    }
}
