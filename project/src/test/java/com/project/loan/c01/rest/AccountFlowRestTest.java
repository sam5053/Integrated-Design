package com.project.loan.c01.rest;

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

@SpringBootTest
@AutoConfigureMockMvc
class AccountFlowRestTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void completesLoginIdentityAndBankCardFlow() throws Exception {
        String username = "user_" + shortId();
        String phone = randomPhone();
        String accountId = register(username, phone);

        String loginBody = loginBody(username, "BORROWER");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.accountId").value(accountId))
                .andExpect(jsonPath("$.realNameStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.realNameVerificationRequired")
                        .value(true));

        String idNumber = "11010119900101" + randomDigits(6);
        mockMvc.perform(post("/api/identity/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(identityBody(accountId, idNumber)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.realNameStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.maskedIdNumber").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.realNameStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.realNameVerificationRequired")
                        .value(false));

        String cardNumber = "622202" + randomDigits(10);
        String lastFour = cardNumber.substring(cardNumber.length() - 4);
        MvcResult bindResult = mockMvc.perform(post("/api/bank-cards/bind")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bankCardBody(accountId, cardNumber)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.cardId").isNotEmpty())
                .andExpect(jsonPath("$.maskedCardNumber")
                        .value("**** **** **** " + lastFour))
                .andReturn();
        String cardId = objectMapper.readTree(
                bindResult.getResponse().getContentAsString()
        ).path("cardId").asText();

        mockMvc.perform(post("/api/bank-cards/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"%s"}
                                """.formatted(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.bankCards.length()").value(1))
                .andExpect(jsonPath("$.bankCards[0].bankName")
                        .value("示例银行"))
                .andExpect(jsonPath("$.bankCards[0].maskedCardNumber")
                        .value("**** **** **** " + lastFour))
                .andExpect(jsonPath("$.bankCards[0].cardId")
                        .value(cardId));
    }

    @Test
    void rejectsRoleMismatchAsBusinessFailure() throws Exception {
        String username = "reviewer_" + shortId();
        register(username, randomPhone());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(username, "REVIEWER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginStatus").value("ROLE_MISMATCH"));
    }

    @Test
    void requiresVerifiedIdentityBeforeBindingCard() throws Exception {
        String accountId = register(
                "unverified_" + shortId(),
                randomPhone()
        );

        mockMvc.perform(post("/api/bank-cards/bind")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bankCardBody(
                                accountId,
                                "622202" + randomDigits(10)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("IDENTITY_NOT_VERIFIED"));
    }

    @Test
    void rejectsBlankFieldsAtRestBoundary() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "account": " ",
                                  "password": "123456",
                                  "requestedRole": "BORROWER"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/bank-cards/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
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
                .andExpect(jsonPath("$.registrationStatus").value("SUCCESS"))
                .andReturn();

        JsonNode body = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );
        return body.path("accountId").asText();
    }

    private String loginBody(String account, String role) {
        return """
                {
                  "account": "%s",
                  "password": "123456",
                  "requestedRole": "%s"
                }
                """.formatted(account, role);
    }

    private String identityBody(String accountId, String idNumber) {
        return """
                {
                  "accountId": "%s",
                  "realName": "张三",
                  "idNumber": "%s"
                }
                """.formatted(accountId, idNumber);
    }

    private String bankCardBody(String accountId, String cardNumber) {
        return """
                {
                  "accountId": "%s",
                  "cardNumber": "%s",
                  "bankName": "示例银行"
                }
                """.formatted(accountId, cardNumber);
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "")
                .substring(0, 10);
    }

    private String randomPhone() {
        return "13" + randomDigits(9);
    }

    private String randomDigits(int length) {
        long bound = (long) Math.pow(10, length);
        return String.format(
                "%0" + length + "d",
                ThreadLocalRandom.current().nextLong(bound)
        );
    }
}
