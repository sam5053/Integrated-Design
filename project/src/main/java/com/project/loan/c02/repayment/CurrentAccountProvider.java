package com.project.loan.c02.repayment;

/*当前账户来源。生产环境必须由认证会话实现。*/
public interface CurrentAccountProvider {

    String currentAccountId();
}
