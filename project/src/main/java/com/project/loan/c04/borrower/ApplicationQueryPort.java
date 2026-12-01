package com.project.loan.c04.borrower;

import java.util.Collection;
import java.util.List;

/*
 * C02 提供的只读申请查询。
 * 写入审批结论的端口属于 UC-11，不在本接口中，避免查询侧实现被迫提供无用方法。
 */
public interface ApplicationQueryPort {

    ReviewApplication getApplication(String applicationId);

    List<ReviewApplication> getApplications(Collection<String> applicationIds);

    PagedApplications searchApplications(Collection<String> userIds,
                                         int pageNo,
                                         int pageSize);
}
