package com.project.loan.c04.borrower;

import jakarta.validation.constraints.NotBlank;

/* REST 借款人详情请求。*/
public record BorrowerDetailRequest(
        @NotBlank(message = "审核员标识不能为空")
        String reviewerId,

        @NotBlank(message = "申请标识不能为空")
        String applicationId
) {

    BorrowerDetailCommand toCommand() {
        return new BorrowerDetailCommand(reviewerId, applicationId);
    }
}
