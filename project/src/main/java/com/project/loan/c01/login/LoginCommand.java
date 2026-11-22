package com.project.loan.c01.login;

/*登录命令，封装用户名或手机号、密码和入口角色*/
public record LoginCommand(
        String account,
        String password,
        UserRole requestedRole
) {
}
