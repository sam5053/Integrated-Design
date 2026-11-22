package com.project.loan.c01.identity_bankcard;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*边界类，接收实名认证、银行卡绑定和银行卡查询请求。*/
@RestController
@RequestMapping("/api")
public class IdentityAndBankCardController {
    private final VerifyIdentityUseCase verifyIdentityUseCase;
    private final BindBankCardUseCase bindBankCardUseCase;
    private final BankCardApplyUseCase bankCardApplyUseCase;

    public IdentityAndBankCardController(
            VerifyIdentityUseCase verifyIdentityUseCase,
            BindBankCardUseCase bindBankCardUseCase,
            BankCardApplyUseCase bankCardApplyUseCase) {
        this.verifyIdentityUseCase = verifyIdentityUseCase;
        this.bindBankCardUseCase = bindBankCardUseCase;
        this.bankCardApplyUseCase = bankCardApplyUseCase;
    }

    @PostMapping("/identity/verify")
    public VerifyIdentityResult verifyIdentity(
            @Valid @RequestBody VerifyIdentityRequest request) {
        return verifyIdentityUseCase.verifyIdentity(request.toCommand());
    }

    @PostMapping("/bank-cards/bind")
    public BindBankCardResult bindBankCard(
            @Valid @RequestBody BindBankCardRequest request) {
        return bindBankCardUseCase.bindBankCard(request.toCommand());
    }

    @PostMapping("/bank-cards/query")
    public BankCardApplyResult queryBankCards(
            @Valid @RequestBody BankCardQueryRequest request) {
        return bankCardApplyUseCase.queryBankCards(request.toCommand());
    }
}
