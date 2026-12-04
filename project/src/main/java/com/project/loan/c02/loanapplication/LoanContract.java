package com.project.loan.c02.loanapplication;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/*贷款合同实体。当前模拟阶段生成稳定合同记录。*/
public class LoanContract {
    private final String contractId;
    private final String applicationId;
    private final ContractStatus contractStatus;
    private final Instant generatedAt;
    private final Instant signedAt;
    private final Instant updatedAt;

    private LoanContract(
            String contractId,
            String applicationId,
            ContractStatus contractStatus,
            Instant generatedAt,
            Instant signedAt,
            Instant updatedAt) {
        this.contractId = Objects.requireNonNull(contractId);
        this.applicationId = Objects.requireNonNull(applicationId);
        this.contractStatus = Objects.requireNonNull(contractStatus);
        this.generatedAt = Objects.requireNonNull(generatedAt);
        this.signedAt = signedAt;
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static LoanContract generate(
            String applicationId,
            Instant now) {
        return new LoanContract(
                UUID.randomUUID().toString(),
                applicationId,
                ContractStatus.GENERATED,
                now,
                null,
                now
        );
    }

    public String getContractId() {
        return contractId;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public ContractStatus getContractStatus() {
        return contractStatus;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }

    public Instant getSignedAt() {
        return signedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
