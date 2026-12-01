package com.project.loan.c01.identity_bankcard;

import java.util.List;

/*银行卡查询结果，返回稳定卡ID、银行名称和脱敏卡号。*/
public record BankCardApplyResult(
        BankCardApplyStatus status,
        List<BankCardSummary> bankCards
) {

    public BankCardApplyResult {
        bankCards = bankCards == null ? List.of() : List.copyOf(bankCards);
    }

    public static BankCardApplyResult failure(BankCardApplyStatus status) {
        return new BankCardApplyResult(status, List.of());
    }

    public static BankCardApplyResult success(
            List<BankCardSummary> bankCards) {
        return new BankCardApplyResult(
                BankCardApplyStatus.SUCCESS,
                bankCards
        );
    }
}
