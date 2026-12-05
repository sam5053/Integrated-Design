package com.project.loan.c04.check;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/* 待审核列表入口。 */
@RestController
@RequestMapping("/checker")
public class PendingReviewController {

    private final PendingReviewService pendingReviewService;

    public PendingReviewController(PendingReviewService pendingReviewService) {
        this.pendingReviewService = pendingReviewService;
    }

    @GetMapping("/pending")
    public PendingReviewResult pending() {
        return pendingReviewService.pending();
    }

    @GetMapping("/application")
    public PendingReviewDetailResult application(
            @RequestParam(required = false) String applicationId) {
        return pendingReviewService.detail(applicationId);
    }
}
