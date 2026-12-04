package com.project.loan.c02.loanapplication;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/*本地申请材料存储，使用内存对象模拟对象存储。*/
@Repository
public class InMemoryApplicationFileStorage
        implements ApplicationFileStorage {
    private final Map<String, byte[]> files = new ConcurrentHashMap<>();

    @Override
    public String store(String accountId, LoanApplicationMaterial material) {
        String storageKey = "memory://applications/"
                + accountId + "/" + UUID.randomUUID();
        files.put(storageKey, material.content());
        return storageKey;
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey != null) {
            files.remove(storageKey);
        }
    }
}
