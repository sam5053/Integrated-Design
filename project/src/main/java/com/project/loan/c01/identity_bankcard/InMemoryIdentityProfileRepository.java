package com.project.loan.c01.identity_bankcard;

import com.project.loan.shared.account.Account;
import com.project.loan.shared.account.InMemoryAccountStore;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/*本地实名资料仓储，同时同步共享账户的实名状态。*/
@Repository
public class InMemoryIdentityProfileRepository
        implements IdentityProfileRepository {
    private final Map<String, IdentityProfile> profiles =
            new ConcurrentHashMap<>();
    private final InMemoryAccountStore accountStore;

    public InMemoryIdentityProfileRepository(
            InMemoryAccountStore accountStore) {
        this.accountStore = accountStore;
    }

    @Override
    public boolean existsByIdNumberOtherUser(
            String idNumber,
            String userId) {
        return profiles.values().stream()
                .anyMatch(profile ->
                        profile.getIdNumber() != null
                                && profile.getIdNumber().equals(idNumber)
                                && !profile.getUserId().equals(userId)
                );
    }

    @Override
    public IdentityProfile findByUserId(String userId) {
        return profiles.get(userId);
    }

    @Override
    public IdentityProfile save(IdentityProfile profile) {
        profiles.put(profile.getUserId(), profile);

        Account account = accountStore.findByAccountId(profile.getUserId());
        if (account != null) {
            account.setRealNameStatus(profile.getRealNameStatus());
        }
        return profile;
    }
}
