package com.project.loan.c04.borrower.dev;

import com.project.loan.c01.login.UserRole;
import com.project.loan.c04.borrower.ReviewAccount;
import com.project.loan.c04.borrower.ReviewAccountPort;
import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.InMemoryAccountStore;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

/*
 * C01 角色查询的本地实现，接入 user_account.role 后删除。
 *
 * 账户仍然来自共享账户存储，只有“谁是审核员”暂由配置决定：
 * c04.review.reviewer-usernames 中列出的用户名在本地联调时视为 REVIEWER。
 * 这样不必给 C01 增加开通审核员的接口，也能验证 C04 的权限拒绝分支。
 */
@Repository
public class DevReviewAccountAdapter implements ReviewAccountPort {

    private final InMemoryAccountStore accountStore;
    private final Set<String> reviewerUsernames;

    public DevReviewAccountAdapter(
            InMemoryAccountStore accountStore,
            @Value("${c04.review.reviewer-usernames:reviewer01}")
            String reviewerUsernames) {
        this.accountStore = accountStore;
        this.reviewerUsernames = Arrays.stream(reviewerUsernames.split(","))
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public ReviewAccount findAccount(String accountId) {
        Account account = accountStore.findByAccountId(accountId);
        if (account == null) {
            return null;
        }
        UserRole role = reviewerUsernames.contains(
                account.getUsername().toLowerCase(Locale.ROOT))
                ? UserRole.REVIEWER
                : UserRole.BORROWER;
        return new ReviewAccount(account.getAccountId(), role, true);
    }
}
