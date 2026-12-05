package com.project.loan.c04.check;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/* 审核记录列表结果。 */
public class ReviewRecordResult {
    public String status;
    public int total;
    public List<Row> records = new ArrayList<>();

    /* 一条审核记录。 */
    public static class Row {
        public String applicationId;
        public String decision;
        public String opinion;
        public Instant reviewedAt;
        public BigDecimal loanAmount;
        public String borrowerName;
    }
}
