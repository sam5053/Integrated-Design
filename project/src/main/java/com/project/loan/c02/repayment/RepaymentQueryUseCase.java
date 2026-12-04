package com.project.loan.c02.repayment;

/*UC-05 本月应还与还款细则查询用例。*/
public interface RepaymentQueryUseCase {

    CurrentMonthRepaymentResult queryCurrentMonth(
            CurrentMonthRepaymentCommand command);

    RepaymentDetailResult queryDetail(
            RepaymentDetailCommand command);
}
