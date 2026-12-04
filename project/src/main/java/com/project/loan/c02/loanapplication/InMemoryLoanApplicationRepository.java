package com.project.loan.c02.loanapplication;

import org.springframework.stereotype.Repository;

/*本地贷款申请写模型仓储。*/
@Repository
public class InMemoryLoanApplicationRepository
        implements LoanApplicationRepository {
    private final InMemoryLoanApplicationStore applicationStore;

    public InMemoryLoanApplicationRepository(
            InMemoryLoanApplicationStore applicationStore) {
        this.applicationStore = applicationStore;
    }

    @Override
    public LoanApplication save(LoanApplication application) {
        return applicationStore.save(application);
    }

    @Override
    public LoanApplication findById(String applicationId) {
        return applicationStore.findById(applicationId);
    }
}
