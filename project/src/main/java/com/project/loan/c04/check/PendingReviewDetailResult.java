package com.project.loan.c04.check;

import java.math.BigDecimal;
import java.time.Instant;

/* 单笔申请的详情：贷款信息 + 借款人 + 实名结果。 */
public class PendingReviewDetailResult {
    public String status;

    public String applicationId;
    public BigDecimal loanAmount;
    public int loanTermMonths;
    public String applicationStatus;
    public Instant applicationDate;
    public String maskedCardNumber;

    public String borrowerName;
    public String phone;
    public String realNameStatus;
    public String realName;
    public String maskedIdNumber;
}
