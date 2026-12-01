package UC_10;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/* C02 分页返回。分页下推到 C02，C04 不做全量拉取后在内存切片。*/
public class PagedApplications {
    public final long total;
    public final List<ReviewApplication> records;

    public PagedApplications(long total, List<ReviewApplication> records) {
        this.total = total;
        this.records = records == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(records));
    }

    public static PagedApplications empty() {
        return new PagedApplications(0, Collections.emptyList());
    }
}
