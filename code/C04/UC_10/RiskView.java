package UC_10;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/* 模型结果视图。available=false 时只有原因和版本，不补默认风险等级。*/
public class RiskView {
    public final boolean available;
    public final String riskAssessmentId;
    public final String riskLevel;
    public final Integer score;
    public final List<String> reasonCodes;
    public final String explanation;
    public final String modelVersion;
    public final Instant assessedAt;
    public final String unavailableReason;

    private RiskView(boolean available,
                     String riskAssessmentId,
                     String riskLevel,
                     Integer score,
                     List<String> reasonCodes,
                     String explanation,
                     String modelVersion,
                     Instant assessedAt,
                     String unavailableReason) {
        this.available = available;
        this.riskAssessmentId = riskAssessmentId;
        this.riskLevel = riskLevel;
        this.score = score;
        this.reasonCodes = reasonCodes == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(reasonCodes));
        this.explanation = explanation;
        this.modelVersion = modelVersion;
        this.assessedAt = assessedAt;
        this.unavailableReason = unavailableReason;
    }

    public static RiskView available(RiskResultView result,
                                     String explanation,
                                     List<String> reasonCodes) {
        return new RiskView(
                true,
                result.riskAssessmentId,
                result.riskLevel,
                result.score,
                reasonCodes,
                explanation,
                result.modelVersion,
                result.assessedAt,
                null
        );
    }

    public static RiskView unavailable(String reason, String modelVersion) {
        return new RiskView(
                false,
                null,
                null,
                null,
                Collections.emptyList(),
                null,
                modelVersion,
                null,
                reason
        );
    }
}
