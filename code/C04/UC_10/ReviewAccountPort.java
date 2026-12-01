package UC_10;

/* C01 提供的调用者账户查询。查不到返回 null，不抛异常。*/
public interface ReviewAccountPort {
    ReviewAccount findAccount(String accountId);
}
