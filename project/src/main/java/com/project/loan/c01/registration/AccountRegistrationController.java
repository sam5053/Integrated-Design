package com.project.loan.c01.registration;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountRegistrationController {

    /*边界类，处理注册请求，将注册信息传递给用例 */
    private final RegisterAccountUseCase registerAccountUseCase;

    public AccountRegistrationController(RegisterAccountUseCase registerAccountUseCase) {
        /*构造方法，初始化注册用例 */
        this.registerAccountUseCase = registerAccountUseCase;
    }

    @PostMapping("/register")
    public RegisterAccountResult registerAccount(
            @Valid @RequestBody RegisterAccountRequest request) {
        /*REST 请求先转换为内部 Command，再调用注册用例 */
        return registerAccountUseCase.registerAccount(request.toCommand());
    }
}
