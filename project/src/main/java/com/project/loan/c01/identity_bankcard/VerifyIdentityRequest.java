package com.project.loan.c01.identity_bankcard;

import jakarta.validation.constraints.NotBlank;

/*REST 实名认证请求，accountId 会转换为内部 userId。*/
public record VerifyIdentityRequest(
        @NotBlank(message = "账户ID不能为空")
        String accountId,

        @NotBlank(message = "真实姓名不能为空")
        String realName,

        @NotBlank(message = "身份证号不能为空")
        String idNumber
) {

    VerifyIdentityCommand toCommand() {
        return new VerifyIdentityCommand(accountId, realName, idNumber);
    }
}
