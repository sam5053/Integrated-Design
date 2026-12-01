package com.project.loan.c04.borrower;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/*
 * UC-10 应用服务。
 * 只读取 C01/C02/C03 的受控摘要，不写任何表，也不修改申请状态。
 * 模型结果缺失不是错误：详情照常返回，risk.available=false。
 */
@Service
public class BorrowerInfoService implements BorrowerInfoUseCase {

    private static final int DEFAULT_PAGE_NO = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String ID_NUMBER_PATTERN = "\\d{17}[\\dXx]";
    private static final String REVIEWER_ROLE = "REVIEWER";
    private static final String RISK_UNAVAILABLE = "RISK_RESULT_UNAVAILABLE";

    private final ReviewAccessGuard accessGuard;
    private final IdentitySummaryPort identitySummaryPort;
    private final ApplicationQueryPort applicationQueryPort;
    private final RiskResultQueryPort riskResultQueryPort;
    private final boolean riskModelRequired;

    public BorrowerInfoService(
            ReviewAccessGuard accessGuard,
            IdentitySummaryPort identitySummaryPort,
            ApplicationQueryPort applicationQueryPort,
            RiskResultQueryPort riskResultQueryPort,
            @Value("${c04.review.risk-model-required:false}") boolean riskModelRequired) {
        this.accessGuard = accessGuard;
        this.identitySummaryPort = identitySummaryPort;
        this.applicationQueryPort = applicationQueryPort;
        this.riskResultQueryPort = riskResultQueryPort;
        this.riskModelRequired = riskModelRequired;
    }

    @Override
    public BorrowerSearchResult searchBorrowers(BorrowerSearchCommand command) {
        if (!hasSearchCondition(command)) {
            return BorrowerSearchResult.failure(BorrowerSearchStatus.INVALID_INPUT);
        }
        if (!accessGuard.isReviewer(command.reviewerId())) {
            return BorrowerSearchResult.failure(BorrowerSearchStatus.FORBIDDEN);
        }

        int pageNo = normalizePageNo(command.pageNo());
        int pageSize = normalizePageSize(command.pageSize());

        List<BorrowerIdentity> matches =
                identitySummaryPort.searchByNameOrIdNumber(
                        trim(command.realName()),
                        trim(command.idNumber())
                );
        if (matches == null || matches.isEmpty()) {
            return BorrowerSearchResult.success(0, pageNo, pageSize, List.of());
        }

        Map<String, BorrowerIdentity> identityByUserId = new HashMap<>();
        for (BorrowerIdentity identity : matches) {
            if (identity != null && identity.userId() != null) {
                identityByUserId.putIfAbsent(identity.userId(), identity);
            }
        }
        if (identityByUserId.isEmpty()) {
            return BorrowerSearchResult.success(0, pageNo, pageSize, List.of());
        }

        PagedApplications page = applicationQueryPort.searchApplications(
                identityByUserId.keySet(),
                pageNo,
                pageSize
        );
        if (page == null || page.records().isEmpty()) {
            return BorrowerSearchResult.success(
                    page == null ? 0 : page.total(),
                    pageNo,
                    pageSize,
                    List.of()
            );
        }

        List<BorrowerSummary> records = new ArrayList<>(page.records().size());
        for (ReviewApplication application : page.records()) {
            /* 列表逐行取最新模型结果：P0 的数据量可接受，
               C03 提供批量查询后改为一次读取。 */
            RiskResultView risk = riskResultQueryPort.findLatestValid(
                    application.applicationId(),
                    application.applicationVersion()
            );
            records.add(BorrowerSummary.from(
                    application,
                    identityByUserId.get(application.userId()),
                    risk == null ? null : risk.riskLevel()
            ));
        }
        return BorrowerSearchResult.success(page.total(), pageNo, pageSize, records);
    }

    @Override
    public BorrowerDetailResult queryBorrower(BorrowerDetailCommand command) {
        if (command == null
                || isBlank(command.reviewerId())
                || isBlank(command.applicationId())) {
            return BorrowerDetailResult.failure(BorrowerDetailStatus.INVALID_INPUT);
        }
        if (!accessGuard.isReviewer(command.reviewerId())) {
            return BorrowerDetailResult.failure(BorrowerDetailStatus.FORBIDDEN);
        }

        ReviewApplication application =
                applicationQueryPort.getApplication(command.applicationId());
        if (application == null) {
            return BorrowerDetailResult.failure(
                    BorrowerDetailStatus.APPLICATION_NOT_FOUND
            );
        }

        BorrowerIdentity identity =
                identitySummaryPort.findByUserId(application.userId());

        return BorrowerDetailResult.success(
                ApplicationView.from(application),
                BorrowerView.from(identity),
                application.materials(),
                buildRiskView(application),
                riskModelRequired,
                application.progress()
        );
    }

    private RiskView buildRiskView(ReviewApplication application) {
        RiskResultView result = riskResultQueryPort.findLatestValid(
                application.applicationId(),
                application.applicationVersion()
        );
        if (result == null) {
            /* 模型不可用：不编造风险等级，也不阻断审批。 */
            return RiskView.unavailable(RISK_UNAVAILABLE, null);
        }

        RiskExplanation explanation = riskResultQueryPort.explain(
                result.riskAssessmentId(),
                REVIEWER_ROLE
        );
        String text = explanation != null && !isBlank(explanation.explanation())
                ? explanation.explanation()
                : result.explanation();
        List<String> reasonCodes =
                explanation != null && !explanation.reasonCodes().isEmpty()
                        ? explanation.reasonCodes()
                        : result.reasonCodes();

        return RiskView.available(result, text, reasonCodes);
    }

    private boolean hasSearchCondition(BorrowerSearchCommand command) {
        if (command == null || isBlank(command.reviewerId())) {
            return false;
        }
        String realName = trim(command.realName());
        String idNumber = trim(command.idNumber());
        if (isBlank(realName) && isBlank(idNumber)) {
            return false;
        }
        /* 证件号给了就必须是完整的 18 位，避免把手机号或片段当证件号查询。 */
        return isBlank(idNumber) || idNumber.matches(ID_NUMBER_PATTERN);
    }

    private int normalizePageNo(Integer pageNo) {
        if (pageNo == null || pageNo < DEFAULT_PAGE_NO) {
            return DEFAULT_PAGE_NO;
        }
        return pageNo;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
