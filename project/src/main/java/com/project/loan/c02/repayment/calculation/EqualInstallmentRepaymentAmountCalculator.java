package com.project.loan.c02.repayment.calculation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/*等额本息单期还款额度计算。*/
@Component
public class EqualInstallmentRepaymentAmountCalculator
        implements RepaymentAmountCalculator {
    private static final BigDecimal MONTHS_PER_YEAR =
            BigDecimal.valueOf(12);
    private static final MathContext CALCULATION_CONTEXT =
            MathContext.DECIMAL128;
    private static final int MONEY_SCALE = 2;

    @Override
    public BigDecimal calculateMonthlyRepayment(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int termMonths) {
        validate(principal, annualInterestRate, termMonths);

        if (annualInterestRate.signum() == 0) {
            return principal.divide(
                    BigDecimal.valueOf(termMonths),
                    MONEY_SCALE,
                    RoundingMode.HALF_UP
            );
        }

        BigDecimal monthlyRate = annualInterestRate.divide(
                MONTHS_PER_YEAR,
                CALCULATION_CONTEXT
        );
        BigDecimal growth = BigDecimal.ONE
                .add(monthlyRate)
                .pow(termMonths, CALCULATION_CONTEXT);

        return principal
                .multiply(monthlyRate, CALCULATION_CONTEXT)
                .multiply(growth, CALCULATION_CONTEXT)
                .divide(
                        growth.subtract(BigDecimal.ONE),
                        MONEY_SCALE,
                        RoundingMode.HALF_UP
                );
    }

    private void validate(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int termMonths) {
        if (principal == null || principal.signum() <= 0) {
            throw new IllegalArgumentException("贷款本金必须大于0");
        }
        if (annualInterestRate == null
                || annualInterestRate.signum() < 0) {
            throw new IllegalArgumentException("年化利率不能为负数");
        }
        if (termMonths <= 0) {
            throw new IllegalArgumentException("贷款期数必须大于0");
        }
    }
}
