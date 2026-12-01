package com.project.loan.c04.borrower;

import java.util.List;

/* C02 分页返回。分页下推到 C02，C04 不做全量拉取后再切片。*/
public record PagedApplications(
        long total,
        List<ReviewApplication> records
) {

    public PagedApplications {
        records = records == null ? List.of() : List.copyOf(records);
    }

    public static PagedApplications empty() {
        return new PagedApplications(0, List.of());
    }
}
