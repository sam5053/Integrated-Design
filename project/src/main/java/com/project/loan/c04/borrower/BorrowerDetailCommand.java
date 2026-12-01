package com.project.loan.c04.borrower;

/* 详情用例入参。*/
public record BorrowerDetailCommand(
        String reviewerId,
        String applicationId
) {
}
