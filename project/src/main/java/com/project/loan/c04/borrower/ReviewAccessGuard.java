package com.project.loan.c04.borrower;

import org.springframework.stereotype.Component;

/*
 * C04.1 的访问控制：调用者必须是启用状态的审核员。
 * 申请是否存在、是否可查看由用例在拿到申请后判断，本类只回答“是不是审核员”。
 */
@Component
public class ReviewAccessGuard {

    private final ReviewAccountPort accountPort;

    public ReviewAccessGuard(ReviewAccountPort accountPort) {
        this.accountPort = accountPort;
    }

    public boolean isReviewer(String reviewerId) {
        if (reviewerId == null || reviewerId.isBlank()) {
            return false;
        }
        ReviewAccount account = accountPort.findAccount(reviewerId);
        return account != null && account.isReviewer();
    }
}
