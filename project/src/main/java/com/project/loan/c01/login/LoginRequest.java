package com.project.loan.c01.login;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/*REST 登录请求，外部字段与内部 Command 解耦。*/
public record LoginRequest(
        @NotBlank(message = "账号不能为空")
        String account,

        @NotBlank(message = "密码不能为空")
        String password,

        @NotNull(message = "入口角色不能为空")
        UserRole requestedRole
) {

    LoginCommand toCommand() {
        return new LoginCommand(account, password, requestedRole);
    }
}
