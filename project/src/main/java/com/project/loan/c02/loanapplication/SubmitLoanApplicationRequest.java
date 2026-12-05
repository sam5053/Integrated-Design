package com.project.loan.c02.loanapplication;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import org.springframework.web.multipart.MultipartFile;

/*multipart 贷款申请请求。*/
public class SubmitLoanApplicationRequest {
    @NotBlank(message = "账户ID不能为空")
    private String accountId;

    @NotNull(message = "贷款金额不能为空")
    private BigDecimal loanAmount;

    @NotNull(message = "贷款期限不能为空")
    private BigDecimal loanTerm;

    @NotBlank(message = "银行卡ID不能为空")
    private String cardId;

    private MultipartFile applyFile;

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public BigDecimal getLoanAmount() {
        return loanAmount;
    }

    public void setLoanAmount(BigDecimal loanAmount) {
        this.loanAmount = loanAmount;
    }

    public BigDecimal getLoanTerm() {
        return loanTerm;
    }

    public void setLoanTerm(BigDecimal loanTerm) {
        this.loanTerm = loanTerm;
    }

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public MultipartFile getApplyFile() {
        return applyFile;
    }

    public void setApplyFile(MultipartFile applyFile) {
        this.applyFile = applyFile;
    }

    SubmitLoanApplicationCommand toCommand() {
        return new SubmitLoanApplicationCommand(
                accountId,
                loanAmount,
                loanTerm,
                cardId,
                toMaterial(applyFile)
        );
    }

    private LoanApplicationMaterial toMaterial(MultipartFile file) {
        if (file == null) {
            return null;
        }
        try {
            return new LoanApplicationMaterial(
                    safeFileName(file.getOriginalFilename()),
                    file.getContentType(),
                    file.getSize(),
                    file.getBytes()
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("读取申请材料失败", exception);
        }
    }

    private String safeFileName(String fileName) {
        if (fileName == null) {
            return null;
        }
        String normalized = fileName.replace('\\', '/');
        int separator = normalized.lastIndexOf('/');
        return separator >= 0
                ? normalized.substring(separator + 1)
                : normalized;
    }
}
