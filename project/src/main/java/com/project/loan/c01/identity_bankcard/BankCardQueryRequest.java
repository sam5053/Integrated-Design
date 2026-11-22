package com.project.loan.c01.identity_bankcard;

import jakarta.validation.constraints.NotBlank;

/*REST 银行卡查询请求。*/
public record BankCardQueryRequest(
        @NotBlank(message = "用户标识不能为空")
        String userId
) {

    BankCardApplyCommand toCommand() {
        return new BankCardApplyCommand(userId);
    }
}
