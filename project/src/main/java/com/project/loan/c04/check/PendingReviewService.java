package com.project.loan.c04.check;

import com.project.loan.c01.identity_bankcard.IdentityProfile;
import com.project.loan.c01.identity_bankcard.IdentityProfileRepository;
import com.project.loan.c02.loanapplication.ApplicationStatus;
import com.project.loan.c02.loanapplication.LoanApplication;
import com.project.loan.c02.loanapplication.LoanApplicationQueryPort;
import com.project.loan.c02.loanapplication.LoanApplicationRepository;
import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.AccountRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/* 待审核列表与申请详情。 */
@Service
public class PendingReviewService {

    private final LoanApplicationQueryPort loanApplicationQueryPort;
    private final LoanApplicationRepository loanApplicationRepository;
    private final AccountRepository accountRepository;
    private final IdentityProfileRepository identityProfileRepository;

    public PendingReviewService(
            LoanApplicationQueryPort loanApplicationQueryPort,
            LoanApplicationRepository loanApplicationRepository,
            AccountRepository accountRepository,
            IdentityProfileRepository identityProfileRepository) {
        this.loanApplicationQueryPort = loanApplicationQueryPort;
        this.loanApplicationRepository = loanApplicationRepository;
        this.accountRepository = accountRepository;
        this.identityProfileRepository = identityProfileRepository;
    }

    public PendingReviewResult pending() {
        PendingReviewResult result = new PendingReviewResult();
        result.status = "SUCCESS";

        List<LoanApplication> applications =
                loanApplicationQueryPort.findByStatus(ApplicationStatus.SUBMITTED);
        if (applications == null || applications.isEmpty()) {
            return result;
        }

        for (LoanApplication application : applications) {
            PendingReviewResult.Row row = new PendingReviewResult.Row();
            row.applicationId = application.getApplicationId();
            row.loanAmount = application.getLoanAmount();
            row.loanTermMonths = application.getLoanTermMonths();
            row.applicationDate = application.getApplicationDate();

            Account account = accountRepository.findByAccountId(
                    application.getAccountId());
            //
            if (account != null) {
                row.borrowerName = account.getUsername();
                row.realNameStatus = account.getRealNameStatus() == null
                        ? null
                        : account.getRealNameStatus().name();
            }
            //
            result.rows.add(row);
        }
        return result;
    }

    /* 单笔申请详情：申请信息 + 借款人 + 实名结果。 */
    public PendingReviewDetailResult detail(String applicationId) {
        PendingReviewDetailResult result = new PendingReviewDetailResult();

        if (applicationId == null || applicationId.isBlank()) {
            result.status = "INVALID_INPUT";
            return result;
        }

        LoanApplication application =
                loanApplicationRepository.findById(applicationId.trim());
        if (application == null) {
            result.status = "NOT_FOUND";
            result.applicationId = applicationId;
            return result;
        }

        result.status = "SUCCESS";
        result.applicationId = application.getApplicationId();
        result.loanAmount = application.getLoanAmount();
        result.loanTermMonths = application.getLoanTermMonths();
        result.applicationStatus = application.getApplicationStatus() == null
                ? null
                : application.getApplicationStatus().name();
        result.applicationDate = application.getApplicationDate();
        result.maskedCardNumber = application.getMaskedCardNumber();

        Account account = accountRepository.findByAccountId(
                application.getAccountId());
        if (account != null) {
            result.borrowerName = account.getUsername();
            result.phone = account.getPhone();
            result.realNameStatus = account.getRealNameStatus() == null
                    ? null
                    : account.getRealNameStatus().name();
        }

        IdentityProfile profile = identityProfileRepository.findByAccountId(
                application.getAccountId());
        if (profile != null) {
            result.realName = profile.getRealName();
            result.maskedIdNumber = profile.getMaskedIdNumber();
        }
        return result;
    }
}
