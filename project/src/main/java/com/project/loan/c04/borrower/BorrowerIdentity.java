package com.project.loan.c04.borrower;

/* 贷款人身份摘要，保留原值；C04 输出前统一脱敏。*/
public record BorrowerIdentity(
        String userId,
        String realName,
        String idNumber,
        String phone,
        String realNameStatus
) {
}
