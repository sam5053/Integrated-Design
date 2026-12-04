package com.project.loan.c02.repayment;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

/*本地还款计划存储。计划生成属于其他业务流程，联调时可直接写入测试计划。*/
@Component
public class InMemoryRepaymentPlanStore {
    private final List<RepaymentPlan> plans =
            new CopyOnWriteArrayList<>();

    public synchronized RepaymentPlan add(RepaymentPlan plan) {
        boolean duplicate = plans.stream().anyMatch(
                existing -> existing.getApplicationId().equals(
                        plan.getApplicationId()
                )
                        && existing.getPeriodNo() == plan.getPeriodNo()
        );
        if (duplicate) {
            throw new IllegalStateException("当前申请的期次已经存在");
        }
        plans.add(plan);
        return plan;
    }

    public RepaymentPlan findById(String repaymentId) {
        if (repaymentId == null) {
            return null;
        }
        return plans.stream()
                .filter(plan -> plan.getRepaymentId().equals(repaymentId))
                .findFirst()
                .orElse(null);
    }

    public List<RepaymentPlan> findByApplicationId(String applicationId) {
        if (applicationId == null) {
            return List.of();
        }
        return plans.stream()
                .filter(plan -> plan.getApplicationId().equals(
                        applicationId
                ))
                .toList();
    }

    public List<RepaymentPlan> findByDueDate(
            LocalDate startInclusive,
            LocalDate endExclusive) {
        return plans.stream()
                .filter(plan -> plan.isDueIn(
                        startInclusive,
                        endExclusive
                ))
                .toList();
    }
}
