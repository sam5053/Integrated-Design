package com.project.loan.c02.loanapplication;

import com.project.loan.c01.identity_bankcard.BankCard;
import com.project.loan.c01.identity_bankcard.BankCardRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Repository;

/*本地贷款申请列表读模型，模拟数据库联表读取银行信息。*/
@Repository
public class InMemoryLoanApplicationQueryPort
        implements LoanApplicationQueryPort {
    private final InMemoryLoanApplicationStore applicationStore;
    private final BankCardRepository bankCardRepository;

    public InMemoryLoanApplicationQueryPort(
            InMemoryLoanApplicationStore applicationStore,
            BankCardRepository bankCardRepository) {
        this.applicationStore = applicationStore;
        this.bankCardRepository = bankCardRepository;
    }

    @Override
    public List<LoanApplicationSummary> findByAccountId(String accountId) {
        List<LoanApplicationSummary> summaries = new ArrayList<>();
        for (LoanApplication application
                : applicationStore.findByAccountId(accountId)) {
            BankCard bankCard =
                    bankCardRepository.findByCardIdAndAccountId(
                            application.getCardId(),
                            accountId
                    );
            if (bankCard == null) {
                continue;
            }
            summaries.add(new LoanApplicationSummary(
                    application.getApplicationId(),
                    application.getLoanAmount(),
                    application.getLoanTerm(),
                    application.getApplicationDate(),
                    bankCard.getBankName(),
                    application.getMaskedCardNumber(),
                    application.getApplicationStatus()
            ));
        }
        summaries.sort(
                Comparator.comparing(
                        LoanApplicationSummary::applicationDate
                ).reversed().thenComparing(
                        LoanApplicationSummary::applicationId,
                        Comparator.reverseOrder()
                )
        );
        return summaries;
    }

    @Override
    public List<LoanApplication> findByStatus(ApplicationStatus status) {
        return applicationStore.findByStatus(status);
    }
}
