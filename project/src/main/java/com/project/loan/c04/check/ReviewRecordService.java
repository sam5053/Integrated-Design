package com.project.loan.c04.check;

import com.project.loan.c02.loanapplication.LoanApplication;
import com.project.loan.c02.loanapplication.LoanApplicationRepository;
import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.AccountRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/* UC12：查询已经审批过的记录。 */
@Service
public class ReviewRecordService {

    private final ReviewRecordStore reviewRecordStore;
    private final LoanApplicationRepository loanApplicationRepository;
    private final AccountRepository accountRepository;

    public ReviewRecordService(
            ReviewRecordStore reviewRecordStore,
            LoanApplicationRepository loanApplicationRepository,
            AccountRepository accountRepository) {
        this.reviewRecordStore = reviewRecordStore;
        this.loanApplicationRepository = loanApplicationRepository;
        this.accountRepository = accountRepository;
    }

    /* decision 为空表示查全部，否则只查该结论。 */
    public ReviewRecordResult findAll(String decision) {
        ReviewRecordResult result = new ReviewRecordResult();
        result.status = "SUCCESS";

        List<ReviewRecordStore.Record> records =
                new ArrayList<>(reviewRecordStore.findAll());
        records.sort(Comparator.comparing(
                (ReviewRecordStore.Record record) -> record.reviewedAt
        ).reversed());

        for (ReviewRecordStore.Record record : records) {
            if (decision != null
                    && !decision.isBlank()
                    && !decision.equals(record.decision)) {
                continue;
            }

            ReviewRecordResult.Row row = new ReviewRecordResult.Row();
            row.applicationId = record.applicationId;
            row.decision = record.decision;
            row.opinion = record.opinion;
            row.reviewedAt = record.reviewedAt;

            LoanApplication application =
                    loanApplicationRepository.findById(record.applicationId);
            if (application != null) {
                row.loanAmount = application.getLoanAmount();
                Account account = accountRepository.findByAccountId(
                        application.getAccountId());
                if (account != null) {
                    row.borrowerName = account.getUsername();
                }
            }
            result.records.add(row);
        }

        result.total = result.records.size();
        return result;
    }
}
