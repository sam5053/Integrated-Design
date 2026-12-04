package com.project.loan.c02.loanapplication;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/*本地合同仓储，用 applicationId 唯一约束模拟一对一合同关系。*/
@Repository
public class InMemoryLoanContractRepository
        implements LoanContractRepository {
    private final Map<String, LoanContract> contracts =
            new ConcurrentHashMap<>();

    @Override
    public LoanContract findByApplicationId(String applicationId) {
        if (applicationId == null) {
            return null;
        }
        return contracts.get(applicationId);
    }

    @Override
    public LoanContract save(LoanContract contract) {
        LoanContract existing = contracts.putIfAbsent(
                contract.getApplicationId(),
                contract
        );
        if (existing != null) {
            throw new IllegalStateException("当前申请已经生成合同");
        }
        return contract;
    }
}
