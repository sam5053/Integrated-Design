package UC_10;

import java.util.Collection;
import java.util.List;

/* C01 提供的身份摘要查询。姓名支持模糊，证件号精确匹配。
   返回原值，掩码由 C04 输出前完成。*/
public interface IdentitySummaryPort {
    List<BorrowerIdentity> searchByNameOrIdNumber(String realName, String idNumber);

    BorrowerIdentity findByUserId(String userId);

    List<BorrowerIdentity> findByUserIds(Collection<String> userIds);
}
