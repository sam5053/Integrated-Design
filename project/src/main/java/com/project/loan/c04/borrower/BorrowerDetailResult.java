package com.project.loan.c04.borrower;

import java.util.List;

/* 借款人详情结果。模型不可用时 risk.available=false，其余字段照常返回。*/
public record BorrowerDetailResult(
        BorrowerDetailStatus status,
        ApplicationView application,
        BorrowerView borrower,
        List<MaterialView> materials,
        RiskView risk,
        boolean riskModelRequired,
        List<ProgressNode> progress
) {

    public BorrowerDetailResult {
        materials = materials == null ? List.of() : List.copyOf(materials);
        progress = progress == null ? List.of() : List.copyOf(progress);
    }

    public static BorrowerDetailResult success(ApplicationView application,
                                               BorrowerView borrower,
                                               List<MaterialView> materials,
                                               RiskView risk,
                                               boolean riskModelRequired,
                                               List<ProgressNode> progress) {
        return new BorrowerDetailResult(
                BorrowerDetailStatus.SUCCESS,
                application,
                borrower,
                materials,
                risk,
                riskModelRequired,
                progress
        );
    }

    public static BorrowerDetailResult failure(BorrowerDetailStatus status) {
        return new BorrowerDetailResult(
                status,
                null,
                null,
                List.of(),
                null,
                false,
                List.of()
        );
    }
}
