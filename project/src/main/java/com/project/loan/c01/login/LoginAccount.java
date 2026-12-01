package com.project.loan.c01.login;

import com.project.loan.shared.account.RealNameStatus;

/*登录所需的账户信息快照，由账户仓储查询得到。*/
public record LoginAccount(
        String accountId,
        String username,
        String phone,
        String password,
        UserRole role,
        RealNameStatus realNameStatus
) {
}
