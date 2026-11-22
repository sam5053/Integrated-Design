package com.project.loan.c01.identity_bankcard;

/*实名认证命令。userId 应由可信登录会话填充。*/
public record VerifyIdentityCommand(
        String userId,
        String realName,
        String idNumber
) {
}
