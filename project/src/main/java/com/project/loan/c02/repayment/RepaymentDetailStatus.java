package com.project.loan.c02.repayment;

/*还款细则查询结果状态。*/
public enum RepaymentDetailStatus {
    SUCCESS,
    INVALID_INPUT,
    ACCOUNT_NOT_FOUND,
    REPAYMENT_NOT_FOUND,
    REPAYMENT_NOT_OWNED
}
