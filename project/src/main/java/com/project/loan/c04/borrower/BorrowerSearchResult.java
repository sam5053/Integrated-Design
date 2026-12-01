package com.project.loan.c04.borrower;

import java.util.List;

/* 检索结果。空结果仍返回 SUCCESS，records 为空数组。*/
public record BorrowerSearchResult(
        BorrowerSearchStatus status,
        long total,
        int pageNo,
        int pageSize,
        List<BorrowerSummary> records
) {

    public BorrowerSearchResult {
        records = records == null ? List.of() : List.copyOf(records);
    }

    public static BorrowerSearchResult success(long total,
                                               int pageNo,
                                               int pageSize,
                                               List<BorrowerSummary> records) {
        return new BorrowerSearchResult(
                BorrowerSearchStatus.SUCCESS,
                total,
                pageNo,
                pageSize,
                records
        );
    }

    public static BorrowerSearchResult failure(BorrowerSearchStatus status) {
        return new BorrowerSearchResult(status, 0, 1, 20, List.of());
    }
}
