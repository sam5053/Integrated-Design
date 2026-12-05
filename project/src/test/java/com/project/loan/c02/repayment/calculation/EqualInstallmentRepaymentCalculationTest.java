package com.project.loan.c02.repayment.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.project.loan.c02.repayment.RepaymentPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EqualInstallmentRepaymentCalculationTest {

    private final RepaymentAmountCalculator amountCalculator =
            new EqualInstallmentRepaymentAmountCalculator();
    private final RepaymentScheduleCalculator scheduleCalculator =
            new EqualInstallmentRepaymentScheduleCalculator(
                    amountCalculator
            );

    @Test
    void calculatesEqualInstallmentSchedule() {
        BigDecimal annualRate = new BigDecimal("0.06");
        assertEquals(
                new BigDecimal("4303.32"),
                amountCalculator.calculateMonthlyRepayment(
                        new BigDecimal("50000.00"),
                        annualRate,
                        12
                )
        );

        List<RepaymentPlan> plans = scheduleCalculator.calculateSchedule(
                "application-1",
                new BigDecimal("50000.00"),
                12,
                annualRate,
                LocalDate.of(2026, 12, 10),
                Instant.parse("2026-12-05T00:00:00Z")
        );

        assertEquals(12, plans.size());
        assertEquals(
                new BigDecimal("4053.32"),
                plans.get(0).getPrincipalDue()
        );
        assertEquals(
                new BigDecimal("250.00"),
                plans.get(0).getInterestDue()
        );
        assertEquals(
                new BigDecimal("4303.32"),
                plans.get(0).getTotalDue()
        );
        assertEquals(
                LocalDate.of(2026, 12, 10),
                plans.get(0).getDueDate()
        );
        assertEquals(
                new BigDecimal("4281.93"),
                plans.get(11).getPrincipalDue()
        );
        assertEquals(
                new BigDecimal("21.41"),
                plans.get(11).getInterestDue()
        );
        assertEquals(
                new BigDecimal("4303.34"),
                plans.get(11).getTotalDue()
        );

        BigDecimal principalTotal = plans.stream()
                .map(RepaymentPlan::getPrincipalDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal interestTotal = plans.stream()
                .map(RepaymentPlan::getInterestDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("50000.00"), principalTotal);
        assertEquals(new BigDecimal("1639.86"), interestTotal);
    }

    @Test
    void handlesZeroInterestWithoutLeavingPrincipal() {
        List<RepaymentPlan> plans = scheduleCalculator.calculateSchedule(
                "application-2",
                new BigDecimal("1000.00"),
                12,
                BigDecimal.ZERO,
                LocalDate.of(2026, 12, 10),
                Instant.parse("2026-12-05T00:00:00Z")
        );

        BigDecimal principalTotal = plans.stream()
                .map(RepaymentPlan::getPrincipalDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("1000.00"), principalTotal);
        assertEquals(
                new BigDecimal("0.00"),
                plans.get(11).getInterestDue()
        );
    }
}
