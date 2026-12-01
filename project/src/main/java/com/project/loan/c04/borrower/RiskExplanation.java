package com.project.loan.c04.borrower;

import java.util.List;

/* C03 按角色裁剪后的解释。审核员看到完整原因，贷款人侧不经过这里。*/
public record RiskExplanation(
        String explanation,
        List<String> reasonCodes
) {

    public RiskExplanation {
        reasonCodes = reasonCodes == null ? List.of() : List.copyOf(reasonCodes);
    }
}
