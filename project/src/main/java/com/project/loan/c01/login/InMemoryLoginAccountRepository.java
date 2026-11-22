package com.project.loan.c01.login;

import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.InMemoryAccountStore;
import org.springframework.stereotype.Repository;

/*本地登录仓储，从共享账户存储读取登录所需快照。*/
@Repository
public class InMemoryLoginAccountRepository
        implements LoginAccountRepository {
    private final InMemoryAccountStore accountStore;

    public InMemoryLoginAccountRepository(
            InMemoryAccountStore accountStore) {
        this.accountStore = accountStore;
    }

    @Override
    public LoginAccount findByUsername(String username) {
        return toLoginAccount(accountStore.findByUsername(username));
    }

    @Override
    public LoginAccount findByPhone(String phone) {
        return toLoginAccount(accountStore.findByPhone(phone));
    }

    private LoginAccount toLoginAccount(Account account) {
        if (account == null) {
            return null;
        }
        return new LoginAccount(
                account.getAccountId(),
                account.getUsername(),
                account.getPhone(),
                account.getPassword(),
                UserRole.BORROWER,
                account.getRealNameStatus()
        );
    }
}
