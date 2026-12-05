package com.project.loan.c02.loanapplication;

import java.math.BigDecimal;

/*创建贷款申请命令。*/
public record SubmitLoanApplicationCommand(
        String accountId,
        BigDecimal loanAmount,
        BigDecimal loanTerm,
        String cardId,
        LoanApplicationMaterial applyFile
) {
}
