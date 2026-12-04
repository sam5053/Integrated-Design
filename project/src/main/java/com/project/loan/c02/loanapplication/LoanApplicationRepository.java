package com.project.loan.c02.loanapplication;

/*贷款申请写模型仓储。*/
public interface LoanApplicationRepository {

    LoanApplication save(LoanApplication application);

    LoanApplication findById(String applicationId);
}
