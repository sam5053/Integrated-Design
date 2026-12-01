package com.project.loan.c01.identity_bankcard;

/*实名认证命令。accountId 应由可信登录会话填充。*/
public record VerifyIdentityCommand(
        String accountId,
        String realName,
        String idNumber
) {
}
