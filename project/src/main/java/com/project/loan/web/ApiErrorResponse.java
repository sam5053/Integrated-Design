package com.project.loan.web;

/*REST 接口的统一错误响应。*/
public record ApiErrorResponse(String code, String message) {
}
