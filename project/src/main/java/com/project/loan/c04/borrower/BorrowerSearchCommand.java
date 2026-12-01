package com.project.loan.c04.borrower;

/* 检索用例入参。pageNo/pageSize 用包装类型区分“未传”和 0。*/
public record BorrowerSearchCommand(
        String reviewerId,
        String realName,
        String idNumber,
        Integer pageNo,
        Integer pageSize
) {
}
