package com.project.loan.c02.loanapplication;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*UC-04 贷款申请边界类。*/
@RestController
@RequestMapping("/api/loan-applications")
public class LoanApplicationController {
    private final LoanApplicationUseCase loanApplicationUseCase;

    public LoanApplicationController(
            LoanApplicationUseCase loanApplicationUseCase) {
        this.loanApplicationUseCase = loanApplicationUseCase;
    }

    @PostMapping("/list")
    public LoanApplicationListResult listApplications(
            @Valid @RequestBody LoanApplicationListRequest request) {
        return loanApplicationUseCase.listApplications(request.toCommand());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SubmitLoanApplicationResult submitApplication(
            @Valid @ModelAttribute SubmitLoanApplicationRequest request) {
        return loanApplicationUseCase.submitApplication(request.toCommand());
    }
}
