package com.project.loan.c04.borrower;

import java.util.List;

/*
 * C01 提供的身份摘要查询。
 * 姓名支持模糊、证件号精确匹配；返回原值，掩码由 C04 完成。
 * C01 目前没有“按姓名/证件号检索”的能力，见 UC-10 契约第 11 节。
 */
public interface IdentitySummaryPort {

    List<BorrowerIdentity> searchByNameOrIdNumber(String realName, String idNumber);

    BorrowerIdentity findByUserId(String userId);
}
