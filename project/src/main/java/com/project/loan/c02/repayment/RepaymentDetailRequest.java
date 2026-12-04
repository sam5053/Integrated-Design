package com.project.loan.c02.repayment;

import jakarta.validation.constraints.NotBlank;

/*还款细则 REST 请求，当前账户由可信上下文提供。*/
public record RepaymentDetailRequest(
        @NotBlank(message = "还款记录ID不能为空")
        String repaymentId
) {

    RepaymentDetailCommand toCommand(String accountId) {
        return new RepaymentDetailCommand(accountId, repaymentId);
    }
}
