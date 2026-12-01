package UC_10;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/* C03 的最新有效模型结果。模型不可用时查询返回 null，用 null 表达缺失。*/
public class RiskResultView {
    public final String riskAssessmentId;
    public final String riskLevel;
    public final Integer score;
    public final List<String> reasonCodes;
    public final String explanation;
    public final String modelVersion;
    public final Instant assessedAt;

    public RiskResultView(String riskAssessmentId,
                          String riskLevel,
                          Integer score,
                          List<String> reasonCodes,
                          String explanation,
                          String modelVersion,
                          Instant assessedAt) {
        this.riskAssessmentId = riskAssessmentId;
        this.riskLevel = riskLevel;
        this.score = score;
        this.reasonCodes = reasonCodes == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(reasonCodes));
        this.explanation = explanation;
        this.modelVersion = modelVersion;
        this.assessedAt = assessedAt;
    }
}
