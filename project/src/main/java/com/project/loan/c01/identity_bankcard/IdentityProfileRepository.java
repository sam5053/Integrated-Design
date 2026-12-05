package com.project.loan.c01.identity_bankcard;

/*实名资料仓储接口。*/
public interface IdentityProfileRepository {

    boolean existsByIdNumberOtherAccount(String idNumber, String accountId);

    IdentityProfile findByAccountId(String accountId);

    IdentityProfile findByIdNumber(String idNumber);

    IdentityProfile save(IdentityProfile profile);
}
