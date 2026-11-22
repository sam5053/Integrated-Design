package com.project.loan.c01.registration;

import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.AccountRepository;
import org.springframework.stereotype.Service;

@Service
public class AccountRegistrationService implements RegisterAccountUseCase {
    /*实现类，处理注册逻辑，调用仓储保存账户信息 */
    private final AccountRepository accountRepository;

    public AccountRegistrationService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public RegisterAccountResult registerAccount(RegisterAccountCommand command){
        if (accountRepository.existsByUsername(command.username())) {
            /* 用户名已存在 */
            return new RegisterAccountResult(
                    null,
                    null,
                    RegistrationStatus.USERNAME_ALREADY_EXISTS
            );
        }

        if (accountRepository.existsByPhone(command.phone())) {
            /* 手机号已存在 */
            return new RegisterAccountResult(
                    null,
                    null,
                    RegistrationStatus.PHONE_ALREADY_EXISTS
            );
        }

        Account account = new Account(command.username(), command.password(), command.phone());
        accountRepository.save(account);

        return new RegisterAccountResult(
                account.getAccountId(),
                account.getRealNameStatus(),
                RegistrationStatus.SUCCESS
        );
    }
}
