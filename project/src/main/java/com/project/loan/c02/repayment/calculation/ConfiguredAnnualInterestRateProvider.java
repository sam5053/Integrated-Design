package com.project.loan.c02.repayment.calculation;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/*本地模拟使用的固定年化利率，生产环境应替换为产品定价或审批结果。*/
@Component
public class ConfiguredAnnualInterestRateProvider
        implements AnnualInterestRateProvider {
    private final BigDecimal annualInterestRate;

    public ConfiguredAnnualInterestRateProvider(
            @Value("${c02.repayment.annual-interest-rate:0.06}")
            BigDecimal annualInterestRate) {
        if (annualInterestRate == null
                || annualInterestRate.signum() < 0) {
            throw new IllegalArgumentException("年化利率不能为负数");
        }
        this.annualInterestRate = annualInterestRate;
    }

    @Override
    public BigDecimal findAnnualInterestRate(int termMonths) {
        if (termMonths <= 0) {
            throw new IllegalArgumentException("贷款期数必须大于0");
        }
        return annualInterestRate;
    }
}
