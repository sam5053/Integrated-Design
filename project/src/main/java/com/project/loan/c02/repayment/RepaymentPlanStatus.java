package com.project.loan.c02.repayment;

/*还款计划行状态。*/
public enum RepaymentPlanStatus {
    PENDING,
    PARTIALLY_PAID,//部分还款
    PAID,
    OVERDUE
}
