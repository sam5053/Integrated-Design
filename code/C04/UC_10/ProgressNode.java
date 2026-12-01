package UC_10;

import java.time.Instant;

/* 只读进度节点，由 C02 提供，C04 不计算阶段。*/
public class ProgressNode {
    public final String stage;
    public final String status;
    public final Instant updatedAt;

    public ProgressNode(String stage, String status, Instant updatedAt) {
        this.stage = stage;
        this.status = status;
        this.updatedAt = updatedAt;
    }
}
