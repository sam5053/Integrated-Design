package com.project.loan.c02.repayment;

import com.project.loan.shared.account.AccountRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/*UC-05 还款查询应用服务。*/
@Service
public class RepaymentQueryService implements RepaymentQueryUseCase {
    private static final ZoneId BUSINESS_ZONE =
            ZoneId.of("Asia/Shanghai");

    private final AccountRepository accountRepository;
    private final RepaymentQueryPort repaymentQueryPort;
    private final Clock clock;

    public RepaymentQueryService(
            AccountRepository accountRepository,
            RepaymentQueryPort repaymentQueryPort,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.repaymentQueryPort = repaymentQueryPort;
        this.clock = clock;
    }

    @Override
    public CurrentMonthRepaymentResult queryCurrentMonth(
            CurrentMonthRepaymentCommand command) {
        if (command == null || isBlank(command.accountId())) {
            return CurrentMonthRepaymentResult.failure(
                    RepaymentQueryStatus.INVALID_INPUT
            );
        }

        String accountId = command.accountId().trim();
        if (accountRepository.findByAccountId(accountId) == null) {
            return CurrentMonthRepaymentResult.failure(
                    RepaymentQueryStatus.ACCOUNT_NOT_FOUND
            );
        }

        LocalDate today = LocalDate.now(clock.withZone(BUSINESS_ZONE));
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate nextMonthStart = monthStart.plusMonths(1);
        List<RepaymentDueView> dueViews =
                repaymentQueryPort.findDueBetween(
                        accountId,
                        monthStart,
                        nextMonthStart
                );

        List<RepaymentDueSummary> summaries = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (RepaymentDueView dueView : dueViews) {
            summaries.add(new RepaymentDueSummary(
                    dueView.repaymentId(),
                    dueView.applicationDate(),
                    dueView.dueThisMonth()
            ));
            total = total.add(dueView.dueThisMonth());
        }
        return CurrentMonthRepaymentResult.success(
                total.setScale(2),
                summaries
        );
    }

    @Override
    public RepaymentDetailResult queryDetail(
            RepaymentDetailCommand command) {
        if (command == null
                || isBlank(command.accountId())
                || isBlank(command.repaymentId())) {
            return RepaymentDetailResult.failure(
                    RepaymentDetailStatus.INVALID_INPUT
            );
        }

        String accountId = command.accountId().trim();
        if (accountRepository.findByAccountId(accountId) == null) {
            return RepaymentDetailResult.failure(
                    RepaymentDetailStatus.ACCOUNT_NOT_FOUND
            );
        }

        RepaymentDetailView detail = repaymentQueryPort.findDetail(
                command.repaymentId().trim(),
                accountId
        );
        if (detail == null) {
            return RepaymentDetailResult.failure(
                    RepaymentDetailStatus.REPAYMENT_NOT_FOUND
            );
        }
        return RepaymentDetailResult.success(detail);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
