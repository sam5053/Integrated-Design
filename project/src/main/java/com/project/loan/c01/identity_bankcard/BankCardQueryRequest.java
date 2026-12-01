package com.project.loan.c01.identity_bankcard;

import jakarta.validation.constraints.NotBlank;

/*REST 银行卡查询请求。*/
public record BankCardQueryRequest(
        @NotBlank(message = "账户ID不能为空")
        String accountId
) {

    BankCardApplyCommand toCommand() {
        return new BankCardApplyCommand(accountId);
    }
}
