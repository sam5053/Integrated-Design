package com.project.loan.c02.repayment;

import jakarta.validation.constraints.NotBlank;

/*还款细则 REST 请求，仅使用 repaymentId 查询。*/
public record RepaymentDetailRequest(
        @NotBlank(message = "还款记录ID不能为空")
        String repaymentId
) {

    RepaymentDetailCommand toCommand() {
        return new RepaymentDetailCommand(repaymentId);
    }
}
