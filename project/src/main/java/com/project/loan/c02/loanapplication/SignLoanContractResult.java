package com.project.loan.c02.loanapplication;

/*合同模拟签署结果。*/
public record SignLoanContractResult(
        ContractSignStatus status,
        String contractId
) {

    public static SignLoanContractResult success(LoanContract contract) {
        return new SignLoanContractResult(
                ContractSignStatus.SUCCESS,
                contract.getContractId()
        );
    }

    public static SignLoanContractResult failure(ContractSignStatus status) {
        return new SignLoanContractResult(status, null);
    }
}
