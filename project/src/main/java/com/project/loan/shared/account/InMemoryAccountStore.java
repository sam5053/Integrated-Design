package com.project.loan.shared.account;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

/*
 * 本地开发阶段的共享账户存储。
 * 注册、登录和实名认证适配器读取同一份数据，接入 MySQL 后整体替换。
 */
@Component
public class InMemoryAccountStore {
    private final List<Account> accounts = new CopyOnWriteArrayList<>();

    public void add(Account account) {
        accounts.add(account);
    }

    public boolean existsByUsername(String username) {
        return accounts.stream()
                .anyMatch(account -> account.getUsername().equals(username));
    }

    public boolean existsByPhone(String phone) {
        return accounts.stream()
                .anyMatch(account -> account.getPhone().equals(phone));
    }

    public Account findByAccountId(String accountId) {
        return accounts.stream()
                .filter(account -> account.getAccountId().equals(accountId))
                .findFirst()
                .orElse(null);
    }

    public Account findByUsername(String username) {
        return accounts.stream()
                .filter(account -> account.getUsername().equals(username))
                .findFirst()
                .orElse(null);
    }

    public Account findByPhone(String phone) {
        return accounts.stream()
                .filter(account -> account.getPhone().equals(phone))
                .findFirst()
                .orElse(null);
    }
}
