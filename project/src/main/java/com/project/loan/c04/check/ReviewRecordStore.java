package com.project.loan.c04.check;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

/* 审核记录存储：审批历史，归 C04 自己管。 */
@Component
public class ReviewRecordStore {
    private final List<Record> records = new CopyOnWriteArrayList<>();

    public void add(Record record) {
        records.add(record);
    }

    public List<Record> findAll() {
        return List.copyOf(records);
    }

    /* 一条审核记录。 */
    public static class Record {
        public String applicationId;
        public String decision;
        public String opinion;
        public Instant reviewedAt;
    }
}
