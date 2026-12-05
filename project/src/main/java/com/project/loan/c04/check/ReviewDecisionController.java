package com.project.loan.c04.check;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/* 审批入口：通过或拒绝。 */
@RestController
@RequestMapping("/checker")
public class ReviewDecisionController {

    private final ReviewDecisionService reviewDecisionService;

    public ReviewDecisionController(
            ReviewDecisionService reviewDecisionService) {
        this.reviewDecisionService = reviewDecisionService;
    }

    @PostMapping("/decision")
    public DecisionResult decide(@RequestBody DecisionRequest request) {
        return reviewDecisionService.decide(request);
    }
}
