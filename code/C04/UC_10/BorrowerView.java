package UC_10;

/* 借款人视图，只含掩码字段。*/
public class BorrowerView {
    public final String userId;
    public final String maskedRealName;
    public final String maskedIdNumber;
    public final String maskedPhone;
    public final String realNameStatus;

    public BorrowerView(String userId,
                        String maskedRealName,
                        String maskedIdNumber,
                        String maskedPhone,
                        String realNameStatus) {
        this.userId = userId;
        this.maskedRealName = maskedRealName;
        this.maskedIdNumber = maskedIdNumber;
        this.maskedPhone = maskedPhone;
        this.realNameStatus = realNameStatus;
    }

    public static BorrowerView from(BorrowerIdentity identity) {
        if (identity == null) {
            return new BorrowerView(null, null, null, null, "UNKNOWN");
        }
        return new BorrowerView(
                identity.userId,
                Masking.realName(identity.realName),
                Masking.idNumber(identity.idNumber),
                Masking.phone(identity.phone),
                identity.realNameStatus
        );
    }
}
