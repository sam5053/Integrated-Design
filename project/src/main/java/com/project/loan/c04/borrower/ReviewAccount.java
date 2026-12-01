package com.project.loan.c04.borrower;

import com.project.loan.c01.login.UserRole;

/* 审核员账户快照，只包含访问控制需要的字段。*/
public record ReviewAccount(
        String accountId,
        UserRole role,
        boolean enabled
) {

    public boolean isReviewer() {
        return enabled && role == UserRole.REVIEWER;
    }
}
