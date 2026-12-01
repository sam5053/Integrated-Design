package UC_10;

import java.time.Instant;

/* 申请材料摘要，只给类型和一句话说明，不给文件正文。*/
public class MaterialView {
    public final String materialType;
    public final String summary;
    public final Instant submittedAt;

    public MaterialView(String materialType, String summary, Instant submittedAt) {
        this.materialType = materialType;
        this.summary = summary;
        this.submittedAt = submittedAt;
    }
}
