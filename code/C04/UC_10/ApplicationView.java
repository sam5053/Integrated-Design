package UC_10;

import java.math.BigDecimal;
import java.time.Instant;

/* 详情中的申请摘要。不含 userId 和材料，材料单独返回。*/
public class ApplicationView {
    public final String applicationId;
    public final int applicationVersion;
    public final String applicationStatus;
    public final BigDecimal loanAmount;
    public final int loanTerm;
    public final String loanPurpose;
    public final Instant submittedAt;

    public ApplicationView(String applicationId,
                           int applicationVersion,
                           String applicationStatus,
                           BigDecimal loanAmount,
                           int loanTerm,
                           String loanPurpose,
                           Instant submittedAt) {
        this.applicationId = applicationId;
        this.applicationVersion = applicationVersion;
        this.applicationStatus = applicationStatus;
        this.loanAmount = loanAmount;
        this.loanTerm = loanTerm;
        this.loanPurpose = loanPurpose;
        this.submittedAt = submittedAt;
    }

    public static ApplicationView from(ReviewApplication application) {
        return new ApplicationView(
                application.applicationId,
                application.applicationVersion,
                application.applicationStatus,
                application.loanAmount,
                application.loanTerm,
                application.loanPurpose,
                application.submittedAt
        );
    }
}
