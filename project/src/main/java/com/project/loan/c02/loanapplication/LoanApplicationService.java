package com.project.loan.c02.loanapplication;

import com.project.loan.c01.identity_bankcard.BankCard;
import com.project.loan.c01.identity_bankcard.BankCardRepository;
import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.AccountRepository;
import com.project.loan.shared.account.RealNameStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/*UC-04 贷款申请列表与提交应用服务。*/
@Service
public class LoanApplicationService implements LoanApplicationUseCase {
    private static final Set<BigDecimal> ALLOWED_LOAN_TERMS = Set.of(
            new BigDecimal("0.5"),
            BigDecimal.ONE,
            new BigDecimal("2"),
            new BigDecimal("6")
    );
    private static final Set<String> ALLOWED_FILE_TYPES = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/png"
    );
    private static final long MAX_APPLY_FILE_SIZE = 10L * 1024 * 1024;

    private final AccountRepository accountRepository;
    private final BankCardRepository bankCardRepository;
    private final LoanApplicationRepository applicationRepository;
    private final LoanApplicationQueryPort applicationQueryPort;
    private final ApplicationFileStorage fileStorage;

    public LoanApplicationService(
            AccountRepository accountRepository,
            BankCardRepository bankCardRepository,
            LoanApplicationRepository applicationRepository,
            LoanApplicationQueryPort applicationQueryPort,
            ApplicationFileStorage fileStorage) {
        this.accountRepository = accountRepository;
        this.bankCardRepository = bankCardRepository;
        this.applicationRepository = applicationRepository;
        this.applicationQueryPort = applicationQueryPort;
        this.fileStorage = fileStorage;
    }

    @Override
    public LoanApplicationListResult listApplications(
            ListLoanApplicationsCommand command) {
        if (command == null || isBlank(command.accountId())) {
            return LoanApplicationListResult.failure(
                    LoanApplicationQueryStatus.INVALID_INPUT
            );
        }

        String accountId = command.accountId().trim();
        if (accountRepository.findByAccountId(accountId) == null) {
            return LoanApplicationListResult.failure(
                    LoanApplicationQueryStatus.ACCOUNT_NOT_FOUND
            );
        }

        List<LoanApplicationSummary> applications =
                applicationQueryPort.findByAccountId(accountId);
        return LoanApplicationListResult.success(applications);
    }

    @Override
    public SubmitLoanApplicationResult submitApplication(
            SubmitLoanApplicationCommand command) {
        if (command == null
                || isBlank(command.accountId())
                || isBlank(command.cardId())) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.INVALID_INPUT
            );
        }
        if (!isValidLoanAmount(command.loanAmount())) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.INVALID_LOAN_AMOUNT
            );
        }
        if (!isValidLoanTerm(command.loanTerm())) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.INVALID_LOAN_TERM
            );
        }

        String accountId = command.accountId().trim();
        String cardId = command.cardId().trim();
        Account account = accountRepository.findByAccountId(accountId);
        if (account == null) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.ACCOUNT_NOT_FOUND
            );
        }
        if (account.getRealNameStatus() != RealNameStatus.VERIFIED) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.IDENTITY_NOT_VERIFIED
            );
        }

        BankCard bankCard = bankCardRepository.findByCardIdAndAccountId(
                cardId,
                accountId
        );
        if (bankCard == null) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.CARD_NOT_FOUND
            );
        }

        LoanApplicationSubmitStatus fileValidation =
                validateApplyFile(command.applyFile());
        if (fileValidation != LoanApplicationSubmitStatus.SUCCESS) {
            return SubmitLoanApplicationResult.failure(fileValidation);
        }

        String storageKey;
        try {
            storageKey = fileStorage.store(
                    accountId,
                    command.applyFile()
            );
        } catch (RuntimeException exception) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.UPLOAD_FAILED
            );
        }
        if (isBlank(storageKey)) {
            return SubmitLoanApplicationResult.failure(
                    LoanApplicationSubmitStatus.UPLOAD_FAILED
            );
        }

        LoanApplication application = LoanApplication.submit(
                accountId,
                cardId,
                command.loanAmount(),
                command.loanTerm(),
                storageKey,
                bankCard.getMaskedCardNumber(),
                Instant.now()
        );
        try {
            LoanApplication saved = applicationRepository.save(application);
            return SubmitLoanApplicationResult.success(saved);
        } catch (RuntimeException exception) {
            deleteStoredFileQuietly(storageKey);
            throw exception;
        }
    }

    private boolean isValidLoanAmount(BigDecimal loanAmount) {
        return loanAmount != null
                && loanAmount.compareTo(BigDecimal.ZERO) > 0
                && loanAmount.stripTrailingZeros().scale() <= 2;
    }

    private boolean isValidLoanTerm(BigDecimal loanTerm) {
        return loanTerm != null && ALLOWED_LOAN_TERMS.stream()
                .anyMatch(allowed -> allowed.compareTo(loanTerm) == 0);
    }

    private LoanApplicationSubmitStatus validateApplyFile(
            LoanApplicationMaterial applyFile) {
        if (applyFile == null
                || applyFile.size() <= 0
                || applyFile.content().length == 0) {
            return LoanApplicationSubmitStatus.APPLY_FILE_REQUIRED;
        }
        if (applyFile.size() > MAX_APPLY_FILE_SIZE
                || applyFile.size() != applyFile.content().length
                || isBlank(applyFile.originalFileName())
                || isBlank(applyFile.contentType())
                || !ALLOWED_FILE_TYPES.contains(
                applyFile.contentType().toLowerCase())) {
            return LoanApplicationSubmitStatus.APPLY_FILE_INVALID;
        }
        return LoanApplicationSubmitStatus.SUCCESS;
    }

    private void deleteStoredFileQuietly(String storageKey) {
        try {
            fileStorage.delete(storageKey);
        } catch (RuntimeException ignored) {
            /* 文件补偿清理失败不能覆盖原始数据库异常，
            后续再添加日志内容记录 */
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
