package com.project.loan.c02.loanapplication;

/*贷款申请在申请、审核、签约、放款和还款阶段的状态。*/
public enum ApplicationStatus {
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    CONTRACT_SIGNED,
    DISBURSED,//已放款
    REPAYING,
    COMPLETED
}
