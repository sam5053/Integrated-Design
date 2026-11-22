package com.project.loan.c01.registration;

import jakarta.validation.constraints.NotBlank;

/*REST 注册请求，外部字段与内部 Command 解耦。*/
public record RegisterAccountRequest(
        @NotBlank(message = "用户名不能为空")
        String username,

        @NotBlank(message = "密码不能为空")
        String password,

        @NotBlank(message = "手机号不能为空")
        String phone
) {

    RegisterAccountCommand toCommand() {
        return new RegisterAccountCommand(username, password, phone);
    }
}
