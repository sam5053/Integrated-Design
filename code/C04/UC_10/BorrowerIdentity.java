package UC_10;

/* 贷款人身份摘要，保留原值；脱敏由 C04 输出前统一处理。*/
public class BorrowerIdentity {
    public final String userId;
    public final String realName;
    public final String idNumber;
    public final String phone;
    public final String realNameStatus;

    public BorrowerIdentity(String userId,
                            String realName,
                            String idNumber,
                            String phone,
                            String realNameStatus) {
        this.userId = userId;
        this.realName = realName;
        this.idNumber = idNumber;
        this.phone = phone;
        this.realNameStatus = realNameStatus;
    }
}
