package com.project.loan.c04.borrower;

import java.time.Instant;

/* 只读进度节点，由 C02 提供，C04 不计算阶段。*/
public record ProgressNode(
        String stage,
        String status,
        Instant updatedAt
) {
}
