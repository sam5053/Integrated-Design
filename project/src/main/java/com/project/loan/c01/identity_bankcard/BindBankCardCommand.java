package com.project.loan.c01.identity_bankcard;

/*银行卡绑定命令。accountId 应由可信登录会话填充。*/
public record BindBankCardCommand(
        String accountId,
        String cardNumber,
        String bankName
) {
}
