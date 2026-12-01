package com.project.loan.c04.borrower;

/*
 * C01 提供的调用者账户查询。
 * 查不到返回 null，不抛异常；角色以账户记录为准，不接受客户端传入。
 */
public interface ReviewAccountPort {

    ReviewAccount findAccount(String accountId);
}
