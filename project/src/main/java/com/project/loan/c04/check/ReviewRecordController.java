package com.project.loan.c04.check;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/* 审核记录查询入口。 */
@RestController
@RequestMapping("/checker")
public class ReviewRecordController {

    private final ReviewRecordService reviewRecordService;

    public ReviewRecordController(ReviewRecordService reviewRecordService) {
        this.reviewRecordService = reviewRecordService;
    }

    @GetMapping("/records")
    public ReviewRecordResult records(
            @RequestParam(required = false) String decision) {
        return reviewRecordService.findAll(decision);
    }
}
