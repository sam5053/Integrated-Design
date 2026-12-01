package com.project.loan.c04.borrower;

/*
 * C03 提供的模型结果查询。
 * 没有有效结果时返回 null，不抛异常，也不返回“低风险”之类的默认值。
 */
public interface RiskResultQueryPort {

    RiskResultView findLatestValid(String applicationId, int applicationVersion);

    RiskExplanation explain(String riskAssessmentId, String role);
}
