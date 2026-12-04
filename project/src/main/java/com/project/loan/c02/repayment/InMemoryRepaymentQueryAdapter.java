package com.project.loan.c02.repayment;

import com.project.loan.c01.identity_bankcard.BankCard;
import com.project.loan.c01.identity_bankcard.BankCardRepository;
import com.project.loan.c02.loanapplication.LoanApplication;
import com.project.loan.c02.loanapplication.LoanApplicationRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Repository;

/*本地还款查询适配器，模拟 repayment_plan 与贷款申请联表查询。*/
@Repository
public class InMemoryRepaymentQueryAdapter
        implements RepaymentQueryPort {
    private final InMemoryRepaymentPlanStore planStore;
    private final LoanApplicationRepository applicationRepository;
    private final BankCardRepository bankCardRepository;

    public InMemoryRepaymentQueryAdapter(
            InMemoryRepaymentPlanStore planStore,
            LoanApplicationRepository applicationRepository,
            BankCardRepository bankCardRepository) {
        this.planStore = planStore;
        this.applicationRepository = applicationRepository;
        this.bankCardRepository = bankCardRepository;
    }

    @Override
    public List<RepaymentDueView> findDueBetween(
            String accountId,
            LocalDate startInclusive,
            LocalDate endExclusive) {
        List<RepaymentDueView> dueViews = new ArrayList<>();
        for (RepaymentPlan plan : planStore.findByDueDate(
                startInclusive,
                endExclusive
        )) {
            LoanApplication application = applicationRepository.findById(
                    plan.getApplicationId()
            );
            if (application == null
                    || !accountId.equals(application.getAccountId())
                    || !plan.isOutstanding()) {
                continue;
            }
            dueViews.add(new RepaymentDueView(
                    plan.getRepaymentId(),
                    plan.getApplicationId(),
                    application.getApplicationDate(),
                    plan.getDueDate(),
                    plan.getOutstandingAmount()
            ));
        }
        dueViews.sort(
                Comparator.comparing(RepaymentDueView::dueDate)
                        .thenComparing(RepaymentDueView::repaymentId)
        );
        return dueViews;
    }

    @Override
    public RepaymentDetailView findDetail(
            String repaymentId,
            String accountId) {
        RepaymentPlan plan = planStore.findById(repaymentId);
        if (plan == null) {
            return null;
        }

        LoanApplication application = applicationRepository.findById(
                plan.getApplicationId()
        );
        if (application == null
                || !accountId.equals(application.getAccountId())) {
            return null;
        }

        BankCard bankCard = bankCardRepository.findByCardIdAndAccountId(
                application.getCardId(),
                accountId
        );
        if (bankCard == null) {
            return null;
        }

        int remainingPeriods = (int) planStore.findByApplicationId(
                application.getApplicationId()
        ).stream()
                .filter(item ->
                        item.getRepaymentStatus()
                                != RepaymentPlanStatus.PAID
                )
                .count();

        return new RepaymentDetailView(
                plan.getRepaymentId(),
                application.getApplicationId(),
                application.getLoanAmount(),
                bankCard.getBankName(),
                application.getMaskedCardNumber(),
                application.getApplicationDate(),
                remainingPeriods
        );
    }
}
