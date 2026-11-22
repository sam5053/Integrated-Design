package com.project.loan.c01.login;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*边界类，接收登录请求并调用登录用例。*/
@RestController
@RequestMapping("/api/auth")
public class LoginController {
    private final LoginUseCase loginUseCase;

    public LoginController(LoginUseCase loginUseCase) {
        this.loginUseCase = loginUseCase;
    }

    @PostMapping("/login")
    public LoginResult loginByRole(
            @Valid @RequestBody LoginRequest request) {
        return loginUseCase.loginByRole(request.toCommand());
    }
}
