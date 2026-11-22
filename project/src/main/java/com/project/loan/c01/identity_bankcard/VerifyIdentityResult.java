package com.project.loan.c01.identity_bankcard;

import com.project.loan.shared.account.RealNameStatus;

/*实名认证结果。*/
public record VerifyIdentityResult(
        IdentityVerificationStatus status,
        RealNameStatus realNameStatus,
        String maskedIdNumber
) {

    public static VerifyIdentityResult failure(IdentityVerificationStatus status) {
        return new VerifyIdentityResult(
                status,
                RealNameStatus.UNVERIFIED,
                null
        );
    }

    public static VerifyIdentityResult success(IdentityProfile profile) {
        return new VerifyIdentityResult(
                IdentityVerificationStatus.SUCCESS,
                profile.getRealNameStatus(),
                profile.getMaskedIdNumber()
        );
    }
}
