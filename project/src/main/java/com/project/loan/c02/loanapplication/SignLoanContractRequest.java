package com.project.loan.c02.loanapplication;

import jakarta.validation.constraints.NotBlank;

/*贷款合同模拟签署 REST 请求。*/
public record SignLoanContractRequest(
        @NotBlank(message = "贷款申请ID不能为空")
        String applicationId
) {

    SignLoanContractCommand toCommand() {
        return new SignLoanContractCommand(applicationId);
    }
}
