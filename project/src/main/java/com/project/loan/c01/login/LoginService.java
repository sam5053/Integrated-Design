package com.project.loan.c01.login;

import java.util.Objects;
import org.springframework.stereotype.Service;

/*登录服务，实现账户、密码和角色校验*/
@Service
public class LoginService implements LoginUseCase {
    private final LoginAccountRepository accountRepository;

    public LoginService(LoginAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }
    

    @Override
    public LoginResult loginByRole(LoginCommand command) {
        if (!isValid(command)) {
            return failure(LoginStatus.INVALID_INPUT);
        }

        LoginAccount account = accountRepository.findByUsername(command.account());
        if (account == null) {
            account = accountRepository.findByPhone(command.account());
        }

        if (account == null) {
            return failure(LoginStatus.ACCOUNT_NOT_FOUND);
        }

        if (!Objects.equals(account.password(), command.password())) {
            return failure(LoginStatus.PASSWORD_INCORRECT);
        }

        if (account.role() != command.requestedRole()) {
            return failure(LoginStatus.ROLE_MISMATCH);
        }

        return LoginResult.success(account);
    }

    private boolean isValid(LoginCommand command) {
        return command != null
                && command.account() != null
                && !command.account().isBlank()
                && command.password() != null
                && !command.password().isBlank()
                && command.requestedRole() != null;
    }

    private LoginResult failure(LoginStatus status) {
        return LoginResult.failure(status);
    }

}
