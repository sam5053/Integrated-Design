package com.project.loan.c04.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/*
 * UC-10 REST 联调测试。
 * 审核员账户通过注册 + 登录取得 accountId；谁是审核员由
 * c04.review.reviewer-usernames 配置决定，默认 reviewer01。
 */
@SpringBootTest
@AutoConfigureMockMvc
class BorrowerReviewRestTest {

    private static final String REVIEWER_USERNAME = "reviewer01";
    private static final String REVIEWER_PHONE = "13900000001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void reviewerSearchesBorrowerAndOpensDetail() throws Exception {
        String reviewerId = reviewerId();

        mockMvc.perform(post("/api/review/borrowers/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(searchBody(reviewerId, "张", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.records[0].applicationId").value("app-1001"))
                .andExpect(jsonPath("$.records[0].applicationVersion").value(3))
                .andExpect(jsonPath("$.records[0].maskedRealName").value("张*"))
                .andExpect(jsonPath("$.records[0].maskedIdNumber")
                        .value("1101**********1234"))
                .andExpect(jsonPath("$.records[0].riskLevel").value("MEDIUM"));

        mockMvc.perform(post("/api/review/borrowers/detail")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(detailBody(reviewerId, "app-1001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.application.applicationStatus")
                        .value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.borrower.maskedPhone").value("138****8000"))
                .andExpect(jsonPath("$.borrower.realNameStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.materials.length()").value(1))
                .andExpect(jsonPath("$.risk.available").value(true))
                .andExpect(jsonPath("$.risk.riskLevel").value("MEDIUM"))
                .andExpect(jsonPath("$.risk.reasonCodes[0]")
                        .value("DEBT_RATIO_HIGH"))
                .andExpect(jsonPath("$.riskModelRequired").value(false))
                .andExpect(jsonPath("$.progress.length()").value(2));
    }

    @Test
    void modelUnavailableStillReturnsDetail() throws Exception {
        String reviewerId = reviewerId();

        mockMvc.perform(post("/api/review/borrowers/detail")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(detailBody(reviewerId, "app-1003")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.risk.available").value(false))
                .andExpect(jsonPath("$.risk.unavailableReason")
                        .value("RISK_RESULT_UNAVAILABLE"))
                .andExpect(jsonPath("$.risk.riskLevel").doesNotExist());
    }

    @Test
    void rejectsBorrowerCaller() throws Exception {
        String borrowerId = register(
                "borrower_" + shortId(),
                randomPhone()
        );

        mockMvc.perform(post("/api/review/borrowers/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(searchBody(borrowerId, "张", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FORBIDDEN"))
                .andExpect(jsonPath("$.records.length()").value(0));
    }

    @Test
    void requiresNameOrCompleteIdNumber() throws Exception {
        String reviewerId = reviewerId();

        mockMvc.perform(post("/api/review/borrowers/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(searchBody(reviewerId, " ", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVALID_INPUT"));

        mockMvc.perform(post("/api/review/borrowers/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(searchBody(reviewerId, null, "123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVALID_INPUT"));
    }

    @Test
    void reportsUnknownApplication() throws Exception {
        String reviewerId = reviewerId();

        mockMvc.perform(post("/api/review/borrowers/detail")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(detailBody(reviewerId, "app-not-exists")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLICATION_NOT_FOUND"));
    }

    @Test
    void rejectsBlankReviewerIdAtRestBoundary() throws Exception {
        mockMvc.perform(post("/api/review/borrowers/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(searchBody(" ", "张", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private String reviewerId() throws Exception {
        register(REVIEWER_USERNAME, REVIEWER_PHONE);
        return loginForId(REVIEWER_USERNAME);
    }

    private String register(String username, String phone) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "123456",
                                  "phone": "%s"
                                }
                                """.formatted(username, phone)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );
        return body.path("accountId").asText(null);
    }

    private String loginForId(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "account": "%s",
                                  "password": "123456",
                                  "requestedRole": "BORROWER"
                                }
                                """.formatted(username)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginStatus").value("SUCCESS"))
                .andReturn();

        JsonNode body = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );
        return body.path("accountId").asText();
    }

    private String searchBody(String reviewerId,
                              String realName,
                              String idNumber) {
        return """
                {
                  "reviewerId": "%s",
                  "realName": %s,
                  "idNumber": %s,
                  "pageNo": 1,
                  "pageSize": 20
                }
                """.formatted(
                reviewerId,
                jsonString(realName),
                jsonString(idNumber)
        );
    }

    private String detailBody(String reviewerId, String applicationId) {
        return """
                {
                  "reviewerId": "%s",
                  "applicationId": "%s"
                }
                """.formatted(reviewerId, applicationId);
    }

    private String jsonString(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "")
                .substring(0, 10);
    }

    private String randomPhone() {
        return "13" + String.format("%09d",
                ThreadLocalRandom.current().nextLong(1_000_000_000L));
    }
}
