package com.project.loan.c01.identity_bankcard;

/*银行卡查询用例接口。*/
public interface BankCardApplyUseCase {

    BankCardApplyResult queryBankCards(BankCardApplyCommand command);
}
