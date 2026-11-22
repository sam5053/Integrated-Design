package com.project.loan.c01.identity_bankcard;

/*银行卡绑定结果，仅向前端返回脱敏卡号。*/
public record BindBankCardResult(
        BankCardBindingStatus status,
        String cardId,
        String maskedCardNumber
) {

    public static BindBankCardResult failure(BankCardBindingStatus status) {
        return new BindBankCardResult(status, null, null);
    }

    public static BindBankCardResult success(BankCard card) {
        return new BindBankCardResult(
                BankCardBindingStatus.SUCCESS,
                card.getCardId(),
                card.getMaskedCardNumber()
        );
    }
}
