package com.project.loan.c02.repayment.calculation;

import com.project.loan.c02.repayment.RepaymentPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/*
 * 还款计划计算接口。
 * 调用方提供申请标识、本金、期数、利率和首期到期日；
 * 具体还款方式、利息精度和尾差处理由实现类决定。
 */
public interface RepaymentScheduleCalculator {

    List<RepaymentPlan> calculateSchedule(
            String applicationId,
            BigDecimal loanAmount,
            int termMonths,
            BigDecimal annualInterestRate,
            LocalDate firstDueDate,
            Instant now);
}
