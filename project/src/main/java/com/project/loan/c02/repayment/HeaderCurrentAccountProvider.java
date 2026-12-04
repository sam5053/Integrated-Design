package com.project.loan.c02.repayment;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

/*本地联调使用 X-Account-Id 模拟可信登录会话。*/
@Component
@RequestScope(proxyMode = ScopedProxyMode.TARGET_CLASS)
public class HeaderCurrentAccountProvider implements CurrentAccountProvider {
    public static final String ACCOUNT_HEADER = "X-Account-Id";

    private final HttpServletRequest request;

    public HeaderCurrentAccountProvider(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public String currentAccountId() {
        return request.getHeader(ACCOUNT_HEADER);
    }
}
