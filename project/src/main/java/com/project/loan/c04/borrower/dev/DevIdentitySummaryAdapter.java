package com.project.loan.c04.borrower.dev;

import com.project.loan.c04.borrower.BorrowerIdentity;
import com.project.loan.c04.borrower.IdentitySummaryPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/*
 * C01 身份检索的本地实现，接入 UC-10 所需的“按姓名/证件号检索”后删除。
 *
 * 当前 C01 只能按 userId 查实名档案，没有检索能力；本类提供固定演示数据，
 * 让 UC-10 的检索和详情可以先联调。数据与 C02/C03 的本地适配器保持一致。
 */
@Repository
public class DevIdentitySummaryAdapter implements IdentitySummaryPort {

    private final Map<String, BorrowerIdentity> identities = new LinkedHashMap<>();

    public DevIdentitySummaryAdapter() {
        add(new BorrowerIdentity(
                "u-1001", "张三", "110101199001011234", "13800138000", "VERIFIED"));
        add(new BorrowerIdentity(
                "u-1002", "李四", "310101199203044567", "13900139000", "VERIFIED"));
        add(new BorrowerIdentity(
                "u-1003", "王五", "440101198805066789", "13700137000", "UNVERIFIED"));
    }

    private void add(BorrowerIdentity identity) {
        identities.put(identity.userId(), identity);
    }

    @Override
    public List<BorrowerIdentity> searchByNameOrIdNumber(
            String realName,
            String idNumber) {
        List<BorrowerIdentity> matches = new ArrayList<>();
        for (BorrowerIdentity identity : identities.values()) {
            if (matchesName(identity, realName)
                    && matchesIdNumber(identity, idNumber)) {
                matches.add(identity);
            }
        }
        return matches;
    }

    private boolean matchesName(BorrowerIdentity identity, String realName) {
        if (realName == null || realName.isBlank()) {
            return true;
        }
        return identity.realName() != null
                && identity.realName().contains(realName.trim());
    }

    private boolean matchesIdNumber(BorrowerIdentity identity, String idNumber) {
        if (idNumber == null || idNumber.isBlank()) {
            return true;
        }
        return idNumber.trim().equalsIgnoreCase(identity.idNumber());
    }

    @Override
    public BorrowerIdentity findByUserId(String userId) {
        return identities.get(userId);
    }
}
