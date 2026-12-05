package com.project.loan.c02.loanapplication;

import java.util.List;

/*贷款申请列表读模型端口。*/
public interface LoanApplicationQueryPort {

    List<LoanApplicationSummary> findByAccountId(String accountId);

    List<LoanApplication> findByStatus(ApplicationStatus status);
}
