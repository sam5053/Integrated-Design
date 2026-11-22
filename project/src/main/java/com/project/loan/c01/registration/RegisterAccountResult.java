package com.project.loan.c01.registration;

import com.project.loan.shared.account.RealNameStatus;

public record RegisterAccountResult (String accountId, RealNameStatus realNameStatus , RegistrationStatus registrationStatus) {
    /*注册账户结果类，封装了注册账户的结果信息，包括账户ID和实名认证状态 */
}
