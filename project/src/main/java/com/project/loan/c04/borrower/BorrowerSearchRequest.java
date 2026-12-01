package com.project.loan.c04.borrower;

import jakarta.validation.constraints.NotBlank;

/* REST 检索请求。姓名与证件号至少填一个，由用例判断。*/
public record BorrowerSearchRequest(
        @NotBlank(message = "审核员标识不能为空")
        String reviewerId,

        String realName,

        String idNumber,

        Integer pageNo,

        Integer pageSize
) {

    BorrowerSearchCommand toCommand() {
        return new BorrowerSearchCommand(
                reviewerId,
                realName,
                idNumber,
                pageNo,
                pageSize
        );
    }
}
