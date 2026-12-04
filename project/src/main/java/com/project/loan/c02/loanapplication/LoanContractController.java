package com.project.loan.c02.loanapplication;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*UC-04 合同模拟签署边界类。*/
@RestController
@RequestMapping("/api/loan-contracts")
public class LoanContractController {
    private final SignLoanContractUseCase signLoanContractUseCase;

    public LoanContractController(
            SignLoanContractUseCase signLoanContractUseCase) {
        this.signLoanContractUseCase = signLoanContractUseCase;
    }

    @PostMapping("/sign")
    public SignLoanContractResult signContract(
            @Valid @RequestBody SignLoanContractRequest request) {
        return signLoanContractUseCase.signContract(request.toCommand());
    }
}
