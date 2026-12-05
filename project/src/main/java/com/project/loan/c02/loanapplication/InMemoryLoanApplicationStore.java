package com.project.loan.c02.loanapplication;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

/*本地联调共享的贷款申请存储。接入数据库后整体替换。*/
@Component
public class InMemoryLoanApplicationStore {
    private final List<LoanApplication> applications =
            new CopyOnWriteArrayList<>();

    public synchronized LoanApplication save(LoanApplication application) {
        applications.removeIf(
                existing -> existing.getApplicationId().equals(
                        application.getApplicationId()
                )
        );
        applications.add(application);
        return application;
    }

    public LoanApplication findById(String applicationId) {
        if (applicationId == null) {
            return null;
        }
        return applications.stream()
                .filter(application -> application.getApplicationId().equals(
                        applicationId
                ))
                .findFirst()
                .orElse(null);
    }

    public List<LoanApplication> findByAccountId(String accountId) {
        if (accountId == null) {
            return List.of();
        }
        return applications.stream()
                .filter(application -> application.getAccountId().equals(
                        accountId
                ))
                .toList();
    }

    public List<LoanApplication> findByStatus(ApplicationStatus status) {
        if (status == null) {
            return List.of();
        }
        return applications.stream()
                .filter(application ->
                        application.getApplicationStatus() == status)
                .toList();
    }
}
