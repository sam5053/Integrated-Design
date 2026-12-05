package com.project.loan.c02.loanapplication;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/*贷款申请聚合根。*/
public class LoanApplication {
    private final String applicationId;
    private final String accountId;
    private final String cardId;
    private final BigDecimal loanAmount;
    private final BigDecimal loanTerm;
    private final String applyFilePath;
    private final String maskedCardNumber;
    private final Instant applicationDate;
    private ApplicationStatus applicationStatus;
    private Instant updatedAt;

    private LoanApplication(
            String applicationId,
            String accountId,
            String cardId,
            BigDecimal loanAmount,
            BigDecimal loanTerm,
            String applyFilePath,
            String maskedCardNumber,
            Instant applicationDate,
            ApplicationStatus applicationStatus,
            Instant updatedAt) {
        this.applicationId = Objects.requireNonNull(applicationId);
        this.accountId = Objects.requireNonNull(accountId);
        this.cardId = Objects.requireNonNull(cardId);
        this.loanAmount = Objects.requireNonNull(loanAmount);
        this.loanTerm = Objects.requireNonNull(loanTerm);
        this.applyFilePath = Objects.requireNonNull(applyFilePath);
        this.maskedCardNumber = Objects.requireNonNull(maskedCardNumber);
        this.applicationDate = Objects.requireNonNull(applicationDate);
        this.applicationStatus = Objects.requireNonNull(applicationStatus);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static LoanApplication submit(
            String accountId,
            String cardId,
            BigDecimal loanAmount,
            BigDecimal loanTerm,
            String applyFilePath,
            String maskedCardNumber,
            Instant now) {
        return new LoanApplication(
                UUID.randomUUID().toString(),
                accountId,
                cardId,
                loanAmount,
                loanTerm,
                applyFilePath,
                maskedCardNumber,
                now,
                ApplicationStatus.SUBMITTED,
                now
        );
    }

    public synchronized void markApproved(Instant now) {
        if (applicationStatus != ApplicationStatus.SUBMITTED
                && applicationStatus != ApplicationStatus.UNDER_REVIEW) {
            throw new IllegalStateException("当前申请状态不能审批通过");
        }
        applicationStatus = ApplicationStatus.APPROVED;
        updatedAt = Objects.requireNonNull(now);
    }

    public synchronized void markRejected(Instant now) {
        if (applicationStatus != ApplicationStatus.SUBMITTED
                && applicationStatus != ApplicationStatus.UNDER_REVIEW) {
            throw new IllegalStateException("当前申请状态不能拒绝");
        }
        applicationStatus = ApplicationStatus.REJECTED;
        updatedAt = Objects.requireNonNull(now);
    }

    public synchronized void markContractSigned(Instant now) {
        if (applicationStatus != ApplicationStatus.APPROVED) {
            throw new IllegalStateException("只有审核通过的申请可以签署合同");
        }
        applicationStatus = ApplicationStatus.CONTRACT_SIGNED;
        updatedAt = Objects.requireNonNull(now);
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getAccountId() {
        return accountId;
    }

    public String getCardId() {
        return cardId;
    }

    public BigDecimal getLoanAmount() {
        return loanAmount;
    }

    public BigDecimal getLoanTerm() {
        return loanTerm;
    }

    public int getLoanTermMonths() {
        return loanTerm.multiply(BigDecimal.valueOf(12))
                .intValueExact();
    }

    public String getApplyFilePath() {
        return applyFilePath;
    }

    public String getMaskedCardNumber() {
        return maskedCardNumber;
    }

    public Instant getApplicationDate() {
        return applicationDate;
    }

    public synchronized ApplicationStatus getApplicationStatus() {
        return applicationStatus;
    }

    public synchronized Instant getUpdatedAt() {
        return updatedAt;
    }
}
