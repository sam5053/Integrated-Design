package com.project.loan.c02.repayment;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*还款查询使用的可替换时钟。*/
@Configuration
public class RepaymentConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
