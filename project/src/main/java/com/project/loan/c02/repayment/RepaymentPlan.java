package com.project.loan.c02.repayment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/*单期还款计划。应还金额在计划生成时确定，查询阶段只计算剩余金额。*/
public class RepaymentPlan {
    private final String repaymentId;
    private final String applicationId;
    private final int periodNo;
    private final LocalDate dueDate;
    private final BigDecimal principalDue;//本金应还金额
    private final BigDecimal interestDue;//利息应还金额
    private final BigDecimal totalDue;
    private BigDecimal paidAmount;//已还金额
    private RepaymentPlanStatus repaymentStatus;
    private final Instant createdAt;
    private Instant updatedAt;
    private Instant paidAt;

    private RepaymentPlan(
            String repaymentId,
            String applicationId,
            int periodNo,
            LocalDate dueDate,
            BigDecimal principalDue,
            BigDecimal interestDue,
            BigDecimal totalDue,
            BigDecimal paidAmount,
            RepaymentPlanStatus repaymentStatus,
            Instant createdAt,
            Instant updatedAt,
            Instant paidAt) {
        this.repaymentId = Objects.requireNonNull(repaymentId);
        this.applicationId = Objects.requireNonNull(applicationId);
        this.periodNo = periodNo;
        this.dueDate = Objects.requireNonNull(dueDate);
        this.principalDue = Objects.requireNonNull(principalDue);
        this.interestDue = Objects.requireNonNull(interestDue);
        this.totalDue = Objects.requireNonNull(totalDue);
        this.paidAmount = Objects.requireNonNull(paidAmount);
        this.repaymentStatus = Objects.requireNonNull(repaymentStatus);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
        this.paidAt = paidAt;
    }

    public static RepaymentPlan create(
            String applicationId,
            int periodNo,
            LocalDate dueDate,
            BigDecimal principalDue,
            BigDecimal interestDue,
            BigDecimal paidAmount,
            RepaymentPlanStatus repaymentStatus,
            Instant now) {
        BigDecimal totalDue = principalDue.add(interestDue);
        if (periodNo <= 0) {
            throw new IllegalArgumentException("还款期次必须大于0");
        }
        if (!hasValidScale(principalDue)
                || !hasValidScale(interestDue)
                || !hasValidScale(paidAmount)
                || principalDue.signum() < 0
                || interestDue.signum() < 0
                || paidAmount.signum() < 0
                || paidAmount.compareTo(totalDue) > 0) {
            throw new IllegalArgumentException("还款金额不合法");
        }
        Instant paidAt = repaymentStatus == RepaymentPlanStatus.PAID
                ? now
                : null;
        return new RepaymentPlan(
                UUID.randomUUID().toString(),
                applicationId,
                periodNo,
                dueDate,
                principalDue,
                interestDue,
                totalDue,
                paidAmount,
                repaymentStatus,
                now,
                now,
                paidAt
        );
    }

    private static boolean hasValidScale(BigDecimal amount) {//金额最多保留两位小数
        return amount != null
                && amount.stripTrailingZeros().scale() <= 2;
    }

    public BigDecimal getOutstandingAmount() {//剩余应还金额
        BigDecimal outstanding = totalDue.subtract(paidAmount);
        return outstanding.signum() < 0
                ? BigDecimal.ZERO
                : outstanding;
    }

    public boolean isOutstanding() {
        return repaymentStatus != RepaymentPlanStatus.PAID
                && getOutstandingAmount().signum() > 0;
    }

    public boolean isDueIn(
            LocalDate startInclusive,
            LocalDate endExclusive) {
        return !dueDate.isBefore(startInclusive)
                && dueDate.isBefore(endExclusive);
    }

    public String getRepaymentId() {
        return repaymentId;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public int getPeriodNo() {//还款期次
        return periodNo;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public BigDecimal getPrincipalDue() {
        return principalDue;
    }

    public BigDecimal getInterestDue() {
        return interestDue;
    }

    public BigDecimal getTotalDue() {
        return totalDue;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public RepaymentPlanStatus getRepaymentStatus() {
        return repaymentStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }
}
