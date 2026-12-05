package com.project.loan.c04.check;

import com.project.loan.c02.loanapplication.ApplicationStatus;
import com.project.loan.c02.loanapplication.LoanApplication;
import com.project.loan.c02.loanapplication.LoanApplicationRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;

/* UC11：审核员提交通过或拒绝。 */
// 这个代码还没怎么看，只知道个大概
@Service
public class ReviewDecisionService {

    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";
    private static final int MAX_OPINION_LENGTH = 500;

    private final LoanApplicationRepository loanApplicationRepository;
    private final ReviewRecordStore reviewRecordStore;

    public ReviewDecisionService(
            LoanApplicationRepository loanApplicationRepository,
            ReviewRecordStore reviewRecordStore) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.reviewRecordStore = reviewRecordStore;
    }

    public DecisionResult decide(DecisionRequest request) {
        DecisionResult result = new DecisionResult();

        /* 1. 参数校验 */
        if (request == null
                || isBlank(request.getApplicationId())
                || isBlank(request.getOpinion())
                || !isValidDecision(request.getDecision())) {
            result.status = "INVALID_INPUT";
            return result;
        }
        String applicationId = request.getApplicationId().trim();
        String opinion = request.getOpinion().trim();
        if (opinion.length() > MAX_OPINION_LENGTH) {
            result.status = "INVALID_INPUT";
            return result;
        }

        /* 2. 查申请 */
        LoanApplication application =
                loanApplicationRepository.findById(applicationId);
        if (application == null) {
            result.status = "NOT_FOUND";
            result.applicationId = applicationId;
            return result;
        }

        /* 3. 只有待审核的申请能审批 */
        if (application.getApplicationStatus() != ApplicationStatus.SUBMITTED) {
            result.status = "ALREADY_REVIEWED";
            result.applicationId = applicationId;
            result.applicationStatus =
                    application.getApplicationStatus().name();
            return result;
        }

        /* 4. 改状态（对象内部会再检查一次，防止并发重复审批） */
        Instant now = Instant.now();
        try {
            if (APPROVED.equals(request.getDecision())) {
                application.markApproved(now);
            } else {
                application.markRejected(now);
            }
        } catch (IllegalStateException exception) {
            result.status = "ALREADY_REVIEWED";
            result.applicationId = applicationId;
            result.applicationStatus =
                    application.getApplicationStatus().name();
            return result;
        }

        /* 5. 保存 */
        loanApplicationRepository.save(application);

        /* 6. 记一条审核记录 */
        ReviewRecordStore.Record record = new ReviewRecordStore.Record();
        record.applicationId = applicationId;
        record.decision = request.getDecision();
        record.opinion = opinion;
        record.reviewedAt = now;
        reviewRecordStore.add(record);

        /* 7. 返回 */
        result.status = "SUCCESS";
        result.applicationId = applicationId;
        result.decision = request.getDecision();
        result.applicationStatus = application.getApplicationStatus().name();
        result.reviewedAt = now;
        return result;
    }

    private boolean isValidDecision(String decision) {
        return APPROVED.equals(decision) || REJECTED.equals(decision);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
