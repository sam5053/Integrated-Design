package com.project.loan.c04.check;

import com.project.loan.c01.identity_bankcard.IdentityProfile;
import com.project.loan.c01.identity_bankcard.IdentityProfileRepository;
import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.AccountRepository;
import org.springframework.stereotype.Service;

/* UC10：按姓名或身份证号查贷款人，数据从 C01 的真实仓储里查。 */
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final IdentityProfileRepository identityProfileRepository;

    public AccountService(AccountRepository accountRepository,
                          IdentityProfileRepository identityProfileRepository) {
        this.accountRepository = accountRepository;
        this.identityProfileRepository = identityProfileRepository;
    }

    /* 可以只提供一个；两个都给时优先用身份证号。 */
    public String searchAccount(String name, String idCard) {
        if (idCard != null && !idCard.isBlank()) {
            IdentityProfile profile =
                    identityProfileRepository.findByIdNumber(idCard.trim());
            if (profile == null) {
                return "No account found for ID card: " + idCard;
            }
            Account account =
                    accountRepository.findByAccountId(profile.getAccountId());
            if (account == null) {
                return "Account not found for ID card: " + idCard;
            }
            return describe(account, profile);
        }

        if (name != null && !name.isBlank()) {
            Account account = accountRepository.findByUsername(name.trim());
            if (account == null) {
                return "No account found for name: " + name;
            }
            IdentityProfile profile =
                    identityProfileRepository.findByAccountId(
                            account.getAccountId());
            return describe(account, profile);
        }

        return "Please provide either name or ID card for search.";
    }

    private String describe(Account account, IdentityProfile profile) {
        String text = "Account ID: " + account.getAccountId()
                + ", Username: " + account.getUsername()
                + ", Phone: " + account.getPhone()
                + ", Real Name Status: " + account.getRealNameStatus()
                + ", Created At: " + account.getCreatedAt();
        if (profile != null) {
            text += ", Real Name: " + profile.getRealName()
                    + ", ID Card: " + profile.getMaskedIdNumber();
        }
        return text;
    }
}
