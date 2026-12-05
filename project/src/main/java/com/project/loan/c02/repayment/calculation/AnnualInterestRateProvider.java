package com.project.loan.c02.repayment.calculation;

import java.math.BigDecimal;

/*
 * 贷款年化利率查询接口。
 * 利率来源、定价规则和审批结果如何影响利率由后续实现决定。
 */
public interface AnnualInterestRateProvider {

    BigDecimal findAnnualInterestRate(int termMonths);
}
