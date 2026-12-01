package com.project.loan.c04.borrower;

/* 借款人视图，只含掩码字段。*/
public record BorrowerView(
        String userId,
        String maskedRealName,
        String maskedIdNumber,
        String maskedPhone,
        String realNameStatus
) {

    public static BorrowerView from(BorrowerIdentity identity) {
        if (identity == null) {
            return new BorrowerView(null, null, null, null, "UNKNOWN");
        }
        return new BorrowerView(
                identity.userId(),
                Masking.realName(identity.realName()),
                Masking.idNumber(identity.idNumber()),
                Masking.phone(identity.phone()),
                identity.realNameStatus()
        );
    }
}
