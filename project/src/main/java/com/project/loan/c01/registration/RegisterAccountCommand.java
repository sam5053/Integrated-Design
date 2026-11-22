package com.project.loan.c01.registration;

public record RegisterAccountCommand (String username, String password, String phone) {
    /*注册账户命令类，封装了注册账户所需的用户名、密码和手机号信息 */
}