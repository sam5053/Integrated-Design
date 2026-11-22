package com.project.loan.c01.identity_bankcard;

import org.springframework.stereotype.Component;

/*
 * 本地联调使用的外部核验模拟器。
 * 有效输入直接返回 VERIFIED，接入真实外部服务时必须替换。
 */
@Component
public class LocalVerificationProviderClient
        implements VerificationProviderClient {

    @Override
    public ExternalVerificationResult verifyIdentity(
            String realName,
            String idNumber) {
        return new ExternalVerificationResult(
                VerificationResultStatus.VERIFIED
        );
    }
}
