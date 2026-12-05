package com.project.loan.c04.check;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/* 待审核列表结果：状态 + 每一行申请。 */
public class PendingReviewResult {
    public String status;
    public List<Row> rows = new ArrayList<>();

    /* 列表里的一行：申请信息 + 借款人信息。 */
    public static class Row {
        public String applicationId;
        public BigDecimal loanAmount;
        public int loanTermMonths;
        public Instant applicationDate;
        public String borrowerName;
        public String realNameStatus;
    }
}
