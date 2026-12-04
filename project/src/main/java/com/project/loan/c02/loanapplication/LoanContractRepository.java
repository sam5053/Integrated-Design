package com.project.loan.c02.loanapplication;

/*贷款合同仓储。*/
public interface LoanContractRepository {

    LoanContract findByApplicationId(String applicationId);

    LoanContract save(LoanContract contract);
}
