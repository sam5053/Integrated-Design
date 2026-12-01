package UC_10;

import java.math.BigDecimal;
import java.time.Instant;

/* 检索结果中的一行：一笔申请。一名贷款人可能有多笔申请，列表按申请展开。*/
public class BorrowerSummary {
    public final String applicationId;
    public final int applicationVersion;
    public final String maskedRealName;
    public final String maskedIdNumber;
    public final BigDecimal loanAmount;
    public final int loanTerm;
    public final String loanPurpose;
    public final String applicationStatus;
    public final Instant submittedAt;
    public final String riskLevel;

    public BorrowerSummary(String applicationId,
                           int applicationVersion,
                           String maskedRealName,
                           String maskedIdNumber,
                           BigDecimal loanAmount,
                           int loanTerm,
                           String loanPurpose,
                           String applicationStatus,
                           Instant submittedAt,
                           String riskLevel) {
        this.applicationId = applicationId;
        this.applicationVersion = applicationVersion;
        this.maskedRealName = maskedRealName;
        this.maskedIdNumber = maskedIdNumber;
        this.loanAmount = loanAmount;
        this.loanTerm = loanTerm;
        this.loanPurpose = loanPurpose;
        this.applicationStatus = applicationStatus;
        this.submittedAt = submittedAt;
        this.riskLevel = riskLevel;
    }

    public static BorrowerSummary from(ReviewApplication application,
                                       BorrowerIdentity identity,
                                       String riskLevel) {
        return new BorrowerSummary(
                application.applicationId,
                application.applicationVersion,
                identity == null ? null : Masking.realName(identity.realName),
                identity == null ? null : Masking.idNumber(identity.idNumber),
                application.loanAmount,
                application.loanTerm,
                application.loanPurpose,
                application.applicationStatus,
                application.submittedAt,
                riskLevel
        );
    }
}
