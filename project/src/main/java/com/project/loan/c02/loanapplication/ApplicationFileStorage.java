package com.project.loan.c02.loanapplication;

/*贷款申请材料存储端口。*/
public interface ApplicationFileStorage {

    String store(String accountId, LoanApplicationMaterial material);

    void delete(String storageKey);
}
