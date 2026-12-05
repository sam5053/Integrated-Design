package com.project.loan.c04.check;

/* 审批请求：申请ID + 结论 + 意见。 */
public class DecisionRequest {
    private String applicationId;
    private String decision;
    private String opinion;

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getOpinion() {
        return opinion;
    }

    public void setOpinion(String opinion) {
        this.opinion = opinion;
    }
}
