package com.project.loan.c01.identity_bankcard;

/*银行卡查询命令，由前端提交 accountId。*/
public record BankCardApplyCommand(String accountId) {
}
