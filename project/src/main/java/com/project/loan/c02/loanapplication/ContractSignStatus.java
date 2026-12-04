package com.project.loan.c02.loanapplication;

/*贷款合同模拟签署结果状态。*/
public enum ContractSignStatus {
    SUCCESS,
    INVALID_INPUT,
    APPLICATION_NOT_FOUND,
    APPLICATION_NOT_APPROVED,
    CONTRACT_ALREADY_SIGNED,
    CONTRACT_SIGN_FAILED
}
