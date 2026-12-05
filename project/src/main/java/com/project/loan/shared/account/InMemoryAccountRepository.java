package com.project.loan.shared.account;

import org.springframework.stereotype.Repository;

/*
 * 本地开发阶段的内存仓储，用于启动应用和联调 REST 接口。
 * 接入 MySQL 后应由 MyBatis-Plus 仓储实现替换。
 */
@Repository
public class InMemoryAccountRepository implements AccountRepository {
    private final InMemoryAccountStore accountStore;

    public InMemoryAccountRepository(InMemoryAccountStore accountStore) {
        this.accountStore = accountStore;
    }

    @Override
    public boolean existsByUsername(String username) {
        return accountStore.existsByUsername(username);
    }

    @Override
    public boolean existsByPhone(String phone) {
        return accountStore.existsByPhone(phone);
    }

    @Override
    public Account save(Account account) {
        accountStore.add(account);
        return account;
    }

    @Override
    public Account findByAccountId(String accountId) {
        return accountStore.findByAccountId(accountId);
    }

    @Override
    public Account findByUsername(String username) {
        return accountStore.findByUsername(username);
    }
}
