package com.project.loan.c04.borrower;

/* 检索结果状态。业务失败返回 200，由前端检查该字段。*/
public enum BorrowerSearchStatus {
    SUCCESS,
    INVALID_INPUT,
    FORBIDDEN
}
