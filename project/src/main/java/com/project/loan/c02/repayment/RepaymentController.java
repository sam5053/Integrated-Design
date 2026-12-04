package com.project.loan.c02.repayment;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*UC-05 还款查询边界类。*/
@RestController
@RequestMapping("/api/repayments")
public class RepaymentController {
    private final RepaymentQueryUseCase repaymentQueryUseCase;
    private final CurrentAccountProvider currentAccountProvider;

    public RepaymentController(
            RepaymentQueryUseCase repaymentQueryUseCase,
            CurrentAccountProvider currentAccountProvider) {
        this.repaymentQueryUseCase = repaymentQueryUseCase;
        this.currentAccountProvider = currentAccountProvider;
    }

    @PostMapping("/current-month")
    public CurrentMonthRepaymentResult queryCurrentMonth(
            @Valid @RequestBody CurrentMonthRepaymentRequest request) {
        return repaymentQueryUseCase.queryCurrentMonth(
                request.toCommand()
        );
    }

    @PostMapping("/detail")
    public RepaymentDetailResult queryDetail(
            @Valid @RequestBody RepaymentDetailRequest request) {
        return repaymentQueryUseCase.queryDetail(
                request.toCommand(currentAccountProvider.currentAccountId())
        );
    }
}
