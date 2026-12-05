package com.project.loan.c04.check;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController 
@RequestMapping ("/checker")
public class AccountController {  //UC10
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/search")
    public String getMethodName(@RequestParam(required = false) String name, @RequestParam(required = false) String idCard) {
        return accountService.searchAccount(name, idCard);
    }
    
    // @GetMapping("/debug")
    // public String getMethodName() {
    //     return "ok";
    // }
    
}