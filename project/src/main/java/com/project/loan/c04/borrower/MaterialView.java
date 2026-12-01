package com.project.loan.c04.borrower;

import java.time.Instant;

/* 申请材料摘要，只给类型和一句话说明，不给文件正文。*/
public record MaterialView(
        String materialType,
        String summary,
        Instant submittedAt
) {
}
