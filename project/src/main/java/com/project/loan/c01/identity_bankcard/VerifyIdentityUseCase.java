package com.project.loan.c01.identity_bankcard;

/*实名认证用例接口。*/
public interface VerifyIdentityUseCase {

    VerifyIdentityResult verifyIdentity(VerifyIdentityCommand command);
}
