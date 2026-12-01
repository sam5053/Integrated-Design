package com.project.loan.c01.identity_bankcard;

/*银行卡查询返回项，不暴露完整卡号。*/
public record BankCardSummary(
        String cardId,
        String bankName,
        String maskedCardNumber
) {

    public static BankCardSummary from(BankCard bankCard) {
        return new BankCardSummary(
                bankCard.getCardId(),
                bankCard.getBankName(),
                bankCard.getMaskedCardNumber()
        );
    }
}
