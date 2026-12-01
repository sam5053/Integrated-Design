package UC_10;

import UC_02.UserRole;

/* 审核员账户快照，只包含访问控制需要的字段。*/
public class ReviewAccount {
    public final String accountId;
    public final UserRole role;
    public final boolean enabled;

    public ReviewAccount(String accountId, UserRole role, boolean enabled) {
        this.accountId = accountId;
        this.role = role;
        this.enabled = enabled;
    }

    /* 只有启用状态的 REVIEWER 才算审核员。*/
    public boolean isReviewer() {
        return enabled && role == UserRole.REVIEWER;
    }
}
