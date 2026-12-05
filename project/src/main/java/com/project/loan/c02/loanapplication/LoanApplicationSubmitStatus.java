package com.project.loan.c02.loanapplication;

/*贷款申请提交结果状态。*/
public enum LoanApplicationSubmitStatus {
    SUCCESS,
    INVALID_INPUT,
    ACCOUNT_NOT_FOUND,
    IDENTITY_NOT_VERIFIED,
    CARD_NOT_FOUND,
    INVALID_LOAN_AMOUNT,
    INVALID_LOAN_TERM,
    APPLY_FILE_REQUIRED,
    APPLY_FILE_INVALID,
    UPLOAD_FAILED
}
