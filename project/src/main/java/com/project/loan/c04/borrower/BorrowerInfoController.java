package com.project.loan.c04.borrower;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*边界类，接收审核员的贷款人检索与详情请求。*/
@RestController
@RequestMapping("/api/review/borrowers")
public class BorrowerInfoController {

    private final BorrowerInfoUseCase borrowerInfoUseCase;

    public BorrowerInfoController(BorrowerInfoUseCase borrowerInfoUseCase) {
        this.borrowerInfoUseCase = borrowerInfoUseCase;
    }

    @PostMapping("/search")
    public BorrowerSearchResult searchBorrowers(
            @Valid @RequestBody BorrowerSearchRequest request) {
        return borrowerInfoUseCase.searchBorrowers(request.toCommand());
    }

    @PostMapping("/detail")
    public BorrowerDetailResult queryBorrower(
            @Valid @RequestBody BorrowerDetailRequest request) {
        return borrowerInfoUseCase.queryBorrower(request.toCommand());
    }
}
