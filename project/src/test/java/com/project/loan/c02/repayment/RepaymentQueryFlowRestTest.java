package com.project.loan.c02.repayment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class RepaymentQueryFlowRestTest {
    private static final ZoneId BUSINESS_ZONE =
            ZoneId.of("Asia/Shanghai");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InMemoryRepaymentPlanStore planStore;

    @Test
    void calculatesCurrentMonthOutstandingAndReturnsDetail()
            throws Exception {
        String accountId = registerAccount();
        verifyIdentity(accountId);
        String cardNumber = "622202" + randomDigits(10);
        String cardId = bindBankCard(accountId, cardNumber);
        String applicationId = submitApplication(accountId, cardId);

        LocalDate monthStart = LocalDate.now(BUSINESS_ZONE)
                .withDayOfMonth(1);
        Instant now = Instant.now();
        RepaymentPlan partiallyPaid = RepaymentPlan.create(
                applicationId,
                1,
                monthStart.plusDays(3),
                new BigDecimal("900.00"),
                new BigDecimal("100.00"),
                new BigDecimal("200.00"),
                RepaymentPlanStatus.PARTIALLY_PAID,
                now
        );
        RepaymentPlan pending = RepaymentPlan.create(
                applicationId,
                2,
                monthStart.plusDays(4),
                new BigDecimal("1500.00"),
                new BigDecimal("0.00"),
                new BigDecimal("0.00"),
                RepaymentPlanStatus.PENDING,
                now
        );
        planStore.add(partiallyPaid);
        planStore.add(pending);

        planStore.add(RepaymentPlan.create(
                applicationId,
                3,
                monthStart.plusDays(5),
                new BigDecimal("750.00"),
                new BigDecimal("250.00"),
                new BigDecimal("1000.00"),
                RepaymentPlanStatus.PAID,
                now
        ));
        planStore.add(RepaymentPlan.create(
                applicationId,
                4,
                monthStart.plusMonths(1).plusDays(5),
                new BigDecimal("400.00"),
                new BigDecimal("100.00"),
                new BigDecimal("0.00"),
                RepaymentPlanStatus.PENDING,
                now
        ));

        mockMvc.perform(post("/api/repayments/current-month")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"%s"}
                                """.formatted(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.totalDueThisMonth").value(2300.00))
                .andExpect(jsonPath("$.repayments.length()").value(2))
                .andExpect(jsonPath("$.repayments[0].repaymentId")
                        .value(partiallyPaid.getRepaymentId()))
                .andExpect(jsonPath("$.repayments[0].dueThisMonth")
                        .value(800.00))
                .andExpect(jsonPath("$.repayments[1].repaymentId")
                        .value(pending.getRepaymentId()))
                .andExpect(jsonPath("$.repayments[1].dueThisMonth")
                        .value(1500.00));

        mockMvc.perform(post("/api/repayments/detail")
                        .header(
                                HeaderCurrentAccountProvider.ACCOUNT_HEADER,
                                accountId
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"repaymentId":"%s"}
                                """.formatted(
                                partiallyPaid.getRepaymentId()
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.loanAmount").value(50000.00))
                .andExpect(jsonPath("$.bankName").value("示例银行"))
                .andExpect(jsonPath("$.maskedCardNumber")
                        .value("**** **** **** "
                                + cardNumber.substring(
                                cardNumber.length() - 4
                        )))
                .andExpect(jsonPath("$.remainingPeriods").value(3));
    }

    @Test
    void returnsEmptyCurrentMonthAndProtectsRepaymentOwnership()
            throws Exception {
        String accountId = registerAccount();

        mockMvc.perform(post("/api/repayments/current-month")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"%s"}
                                """.formatted(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.totalDueThisMonth").value(0.00))
                .andExpect(jsonPath("$.repayments.length()").value(0));

        mockMvc.perform(post("/api/repayments/detail")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"repaymentId":"missing"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.loanAmount").doesNotExist());

        String otherAccountId = registerAccount();
        mockMvc.perform(post("/api/repayments/detail")
                        .header(
                                HeaderCurrentAccountProvider.ACCOUNT_HEADER,
                                otherAccountId
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"repaymentId":"missing"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REPAYMENT_NOT_FOUND"));
    }

    private String submitApplication(
            String accountId,
            String cardId) throws Exception {
        MvcResult result = mockMvc.perform(
                        multipart("/api/loan-applications")
                                .file(new MockMultipartFile(
                                        "applyFile",
                                        "application.pdf",
                                        "application/pdf",
                                        "%PDF-1.4 demo".getBytes()
                                ))
                                .param("accountId", accountId)
                                .param("loanAmount", "50000.00")
                                .param("cardId", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andReturn();
        return objectMapper.readTree(
                result.getResponse().getContentAsString()
        ).path("applicationId").asText();
    }

    private String registerAccount() throws Exception {
        String username = "repayment_" + shortId();
        MvcResult result = mockMvc.perform(post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "123456",
                                  "phone": "%s"
                                }
                                """.formatted(username, randomPhone())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationStatus")
                        .value("SUCCESS"))
                .andReturn();
        return objectMapper.readTree(
                result.getResponse().getContentAsString()
        ).path("accountId").asText();
    }

    private void verifyIdentity(String accountId) throws Exception {
        mockMvc.perform(post("/api/identity/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "realName": "张三",
                                  "idNumber": "11010119900101%s"
                                }
                                """.formatted(accountId, randomDigits(6))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    private String bindBankCard(
            String accountId,
            String cardNumber) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/bank-cards/bind")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "cardNumber": "%s",
                                  "bankName": "示例银行"
                                }
                                """.formatted(accountId, cardNumber)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andReturn();
        JsonNode body = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );
        return body.path("cardId").asText();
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
