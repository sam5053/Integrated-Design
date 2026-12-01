package UC_10;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/* C03 按角色裁剪后的解释。审核员看到完整原因，贷款人侧不经过这里。*/
public class RiskExplanation {
    public final String explanation;
    public final List<String> reasonCodes;

    public RiskExplanation(String explanation, List<String> reasonCodes) {
        this.explanation = explanation;
        this.reasonCodes = reasonCodes == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(reasonCodes));
    }
}
