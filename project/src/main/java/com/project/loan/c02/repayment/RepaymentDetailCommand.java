package com.project.loan.c02.repayment;

/*还款细则查询命令，accountId 必须来自可信账户上下文。*/
public record RepaymentDetailCommand(
        String accountId,
        String repaymentId
) {
}
