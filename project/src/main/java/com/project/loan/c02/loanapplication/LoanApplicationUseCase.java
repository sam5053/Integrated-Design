package com.project.loan.c02.loanapplication;

/*贷款申请列表与提交用例。*/
public interface LoanApplicationUseCase {

    LoanApplicationListResult listApplications(
            ListLoanApplicationsCommand command);

    SubmitLoanApplicationResult submitApplication(
            SubmitLoanApplicationCommand command);
}
