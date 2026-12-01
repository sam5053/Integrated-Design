package com.project.loan.c01.login;

import com.project.loan.shared.account.RealNameStatus;

/*登录结果，成功时返回账户标识、可信角色和实名状态。*/
public record LoginResult(
        LoginStatus loginStatus,
        String accountId,
        String username,
        UserRole role,
        RealNameStatus realNameStatus
) {

    public static LoginResult success(LoginAccount account) {
        return new LoginResult(
                LoginStatus.SUCCESS,
                account.accountId(),
                account.username(),
                account.role(),
                account.realNameStatus()
        );
    }

    public static LoginResult failure(LoginStatus status) {
        return new LoginResult(status, null, null, null, null);
    }

    public boolean isRealNameVerificationRequired() {
        return loginStatus == LoginStatus.SUCCESS
                && role == UserRole.BORROWER
                && realNameStatus == RealNameStatus.UNVERIFIED;
    }
}
