package com.project.loan.c01.login;

/*账户登录信息仓储接口，数据库实现由外部提供。*/
public interface LoginAccountRepository {

    LoginAccount findByUsername(String username);
    LoginAccount findByPhone(String phone);
}
