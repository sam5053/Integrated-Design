package com.project.loan.c02.loanapplication;

/*贷款合同模拟签署用例。*/
public interface SignLoanContractUseCase {

    SignLoanContractResult signContract(SignLoanContractCommand command);
}
