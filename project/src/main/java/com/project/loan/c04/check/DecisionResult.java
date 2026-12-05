package com.project.loan.c04.check;

import java.time.Instant;

/* 审批结果：状态 + 申请 + 结论 + 新状态 + 时间。 */
public class DecisionResult {
    public String status;
    public String applicationId;
    public String decision;
    public String applicationStatus;
    public Instant reviewedAt;
}
