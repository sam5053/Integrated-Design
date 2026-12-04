package com.project.loan.c02.loanapplication;

import java.util.Arrays;

/*贷款申请材料快照，只在文件存储和校验阶段使用。*/
public record LoanApplicationMaterial(
        String originalFileName,
        String contentType,
        long size,
        byte[] content
) {

    public LoanApplicationMaterial {
        content = content == null
                ? new byte[0]
                : Arrays.copyOf(content, content.length);
    }

    @Override
    public byte[] content() {
        return Arrays.copyOf(content, content.length);
    }
}
