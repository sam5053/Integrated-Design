package UC_10;

/* C04.1 的访问控制：审核员角色、账户可用状态。
   申请是否存在、是否可查看由调用方在拿到申请后判断，本类只回答“是不是审核员”。*/
public class ReviewAccessGuard {
    private final ReviewAccountPort accountPort;

    public ReviewAccessGuard(ReviewAccountPort accountPort) {
        this.accountPort = accountPort;
    }

    public boolean isReviewer(String reviewerId) {
        if (reviewerId == null || reviewerId.isBlank()) {
            return false;
        }
        ReviewAccount account = accountPort.findAccount(reviewerId);
        return account != null && account.isReviewer();
    }
}
