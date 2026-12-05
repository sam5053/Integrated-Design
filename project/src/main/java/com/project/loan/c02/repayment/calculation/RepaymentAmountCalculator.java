package com.project.loan.c02.repayment.calculation;

import java.math.BigDecimal;

/*
 * 单期还款额度计算接口。
 * 本接口只定义计算能力，不规定还款方式和具体公式。
 * annualInterestRate 使用小数比率，例如 5% 传入 0.05。
 */
public interface RepaymentAmountCalculator {

    BigDecimal calculateMonthlyRepayment(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int termMonths);
}
