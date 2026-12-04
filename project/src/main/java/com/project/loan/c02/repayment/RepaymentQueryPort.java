package com.project.loan.c02.repayment;

import java.time.LocalDate;
import java.util.List;

/*还款计划只读查询端口。*/
public interface RepaymentQueryPort {

    List<RepaymentDueView> findDueBetween(
            String accountId,
            LocalDate startInclusive,
            LocalDate endExclusive);

    RepaymentDetailView findDetail(
            String repaymentId,
            String accountId);
}
