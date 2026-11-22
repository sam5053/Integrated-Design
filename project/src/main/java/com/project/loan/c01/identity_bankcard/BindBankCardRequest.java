package com.project.loan.c01.identity_bankcard;

import jakarta.validation.constraints.NotBlank;

/*REST 银行卡绑定请求，accountId 会转换为内部 userId。*/
public record BindBankCardRequest(
        @NotBlank(message = "账户ID不能为空")
        String accountId,

        @NotBlank(message = "银行卡号不能为空")
        String cardNumber,

        @NotBlank(message = "银行名称不能为空")
        String bankName
) {

    BindBankCardCommand toCommand() {
        return new BindBankCardCommand(accountId, cardNumber, bankName);
    }
}
