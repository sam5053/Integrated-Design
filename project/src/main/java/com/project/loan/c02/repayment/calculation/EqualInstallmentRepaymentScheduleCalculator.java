package com.project.loan.c02.repayment.calculation;

import com.project.loan.c02.repayment.RepaymentPlan;
import com.project.loan.c02.repayment.RepaymentPlanStatus;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/*等额本息还款计划计算。*/
@Component
public class EqualInstallmentRepaymentScheduleCalculator
        implements RepaymentScheduleCalculator {
    private static final BigDecimal MONTHS_PER_YEAR =
            BigDecimal.valueOf(12);
    private static final MathContext CALCULATION_CONTEXT =
            MathContext.DECIMAL128;
    private static final int MONEY_SCALE = 2;

    private final RepaymentAmountCalculator amountCalculator;

    public EqualInstallmentRepaymentScheduleCalculator(
            RepaymentAmountCalculator amountCalculator) {
        this.amountCalculator = amountCalculator;
    }

    @Override
    public List<RepaymentPlan> calculateSchedule(
            String applicationId,
            BigDecimal loanAmount,
            int termMonths,
            BigDecimal annualInterestRate,
            LocalDate firstDueDate,
            Instant now) {
        if (applicationId == null || applicationId.isBlank()) {
            throw new IllegalArgumentException("贷款申请ID不能为空");
        }
        if (firstDueDate == null || now == null) {
            throw new IllegalArgumentException("还款日期不能为空");
        }

        BigDecimal monthlyRepayment =
                amountCalculator.calculateMonthlyRepayment(
                        loanAmount,
                        annualInterestRate,
                        termMonths
                );
        BigDecimal monthlyRate = annualInterestRate.divide(
                MONTHS_PER_YEAR,
                CALCULATION_CONTEXT
        );
        BigDecimal remainingPrincipal = loanAmount.setScale(
                MONEY_SCALE,
                RoundingMode.HALF_UP
        );

        List<RepaymentPlan> plans = new ArrayList<>(termMonths);
        for (int periodNo = 1; periodNo <= termMonths; periodNo++) {
            BigDecimal interestDue = remainingPrincipal
                    .multiply(monthlyRate, CALCULATION_CONTEXT)
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            BigDecimal principalDue = periodNo == termMonths
                    ? remainingPrincipal
                    : monthlyRepayment.subtract(interestDue);

            if (principalDue.signum() < 0
                    || principalDue.compareTo(remainingPrincipal) > 0) {
                throw new IllegalStateException("分期本金计算结果不合法");
            }

            remainingPrincipal = remainingPrincipal
                    .subtract(principalDue)
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            plans.add(RepaymentPlan.create(
                    applicationId,
                    periodNo,
                    firstDueDate.plusMonths(periodNo - 1L),
                    principalDue,
                    interestDue,
                    BigDecimal.ZERO.setScale(MONEY_SCALE),
                    RepaymentPlanStatus.PENDING,
                    now
            ));
        }

        return List.copyOf(plans);
    }
}
