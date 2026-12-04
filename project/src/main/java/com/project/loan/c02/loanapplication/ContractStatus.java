package com.project.loan.c02.loanapplication;

/*合同记录状态。当前阶段只生成模拟合同，不执行真实电子签名。*/
public enum ContractStatus {
    GENERATED,
    SIGNED,
    VOID
}
