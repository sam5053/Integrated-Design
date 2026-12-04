package com.project.loan.c01.identity_bankcard;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Repository;

/*本地银行卡仓储，应用重启后数据会丢失。*/
@Repository
public class InMemoryBankCardRepository implements BankCardRepository {
    private final List<BankCard> bankCards = new CopyOnWriteArrayList<>();

    @Override
    public boolean existsByCardNumber(String cardNumber) {
        return bankCards.stream()
                .anyMatch(card ->
                        card.getCardNumber().equals(cardNumber)
                );
    }

    @Override
    public BankCard save(BankCard bankCard) {
        bankCards.add(bankCard);
        return bankCard;
    }

    @Override
    public List<BankCard> findByAccountId(String accountId) {
        return bankCards.stream()
                .filter(card -> card.getAccountId().equals(accountId))
                .toList();
    }

    @Override
    public BankCard findByCardIdAndAccountId(
            String cardId,
            String accountId) {
        if (cardId == null || accountId == null) {
            return null;
        }
        return bankCards.stream()
                .filter(card -> card.getCardId().equals(cardId)
                        && card.getAccountId().equals(accountId))
                .findFirst()
                .orElse(null);
    }
}
