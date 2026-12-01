package UC_10;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/* C02 提供的申请摘要。applicationStatus 已是前端使用的代码值，
   中文枚举到代码的转换由 C02 适配器负责，C04 不再判断中文。*/
public class ReviewApplication {
    public final String applicationId;
    public final int applicationVersion;
    public final String userId;
    public final String applicationStatus;
    public final BigDecimal loanAmount;
    public final int loanTerm;
    public final String loanPurpose;
    public final Instant submittedAt;
    public final List<MaterialView> materials;
    public final List<ProgressNode> progress;

    public ReviewApplication(String applicationId,
                             int applicationVersion,
                             String userId,
                             String applicationStatus,
                             BigDecimal loanAmount,
                             int loanTerm,
                             String loanPurpose,
                             Instant submittedAt,
                             List<MaterialView> materials,
                             List<ProgressNode> progress) {
        this.applicationId = applicationId;
        this.applicationVersion = applicationVersion;
        this.userId = userId;
        this.applicationStatus = applicationStatus;
        this.loanAmount = loanAmount;
        this.loanTerm = loanTerm;
        this.loanPurpose = loanPurpose;
        this.submittedAt = submittedAt;
        this.materials = copyOf(materials);
        this.progress = copyOf(progress);
    }

    private static <T> List<T> copyOf(List<T> source) {
        return source == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(source));
    }
}
