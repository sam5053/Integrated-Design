package com.project.loan.c04.check;

import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

// import org.springframework.beans.factory.annotation.Autowired;

import com.project.loan.shared.account.Account;
@Service 
public class AccountService {

    private final Map<String,Long> book1 = new ConcurrentHashMap<>(); //idCard 
    private final Map<String,Long> book2 = new ConcurrentHashMap<>(); //name
    private final Map<Long,Account> book = new ConcurrentHashMap<>(); //id
    

    public String searchAccount(String name,String idCard) {
        if(idCard!=null){
            Long id = book1.get(idCard);
            if(id!=null){
                Account account = book.get(id);
                return "Account ID: " + account.getAccountId() + ", Username: " + account.getUsername() + ", Phone: " + account.getPhone() + ", Real Name Status: " + account.getRealNameStatus() + ", Created At: " + account.getCreatedAt();
            }
            else{
                return "No account found for ID card: " + idCard;
            }
        }
        else if(name!=null){
            Long id = book2.get(name);
            if(id!=null){
                Account account = book.get(id);
                return "Account ID: " + account.getAccountId() + ", Username: " + account.getUsername() + ", Phone: " + account.getPhone() + ", Real Name Status: " + account.getRealNameStatus() + ", Created At: " + account.getCreatedAt();
            }
            else{
                return "No account found for name: " + name;
            }
        }
        return "Please provide either name or ID card for search.";
        
    }
}
