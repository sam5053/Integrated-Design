package com.project.loan.c02.loanapplication;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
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
class LoanApplicationFlowRestTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoanApplicationRepository applicationRepository;

    @Test
    void completesApplicationListAndContractSigningFlow() throws Exception {
        String accountId = registerAccount();

        mockMvc.perform(post("/api/loan-applications/list")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"%s"}
                                """.formatted(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.applications").isArray())
                .andExpect(jsonPath("$.applications.length()").value(0));

        verifyIdentity(accountId);
        String cardNumber = "622202" + randomDigits(10);
        String cardId = bindBankCard(accountId, cardNumber);

        MvcResult submitResult = mockMvc.perform(
                        multipart("/api/loan-applications")
                                .file(new MockMultipartFile(
                                        "applyFile",
                                        "application.pdf",
                                        "application/pdf",
                                        "%PDF-1.4 demo".getBytes()
                                ))
                                .param("accountId", accountId)
                                .param("loanAmount", "50000.00")
                                .param("loanTerm", "1")
                                .param("cardId", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.applicationId").isNotEmpty())
                .andExpect(jsonPath("$.applicationStatus")
                        .value("SUBMITTED"))
                .andReturn();

        String applicationId = objectMapper.readTree(
                submitResult.getResponse().getContentAsString()
        ).path("applicationId").asText();

        String lastFour = cardNumber.substring(cardNumber.length() - 4);
        mockMvc.perform(post("/api/loan-applications/list")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"%s"}
                                """.formatted(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.applications.length()").value(1))
                .andExpect(jsonPath("$.applications[0].applicationId")
                        .value(applicationId))
                .andExpect(jsonPath("$.applications[0].loanAmount")
                        .value(50000.00))
                .andExpect(jsonPath("$.applications[0].loanTerm")
                        .value(1))
                .andExpect(jsonPath("$.applications[0].bankName")
                        .value("示例银行"))
                .andExpect(jsonPath("$.applications[0].maskedCardNumber")
                        .value("**** **** **** " + lastFour))
                .andExpect(jsonPath("$.applications[0].applicationStatus")
                        .value("SUBMITTED"));

        mockMvc.perform(post("/api/loan-contracts/sign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicationId":"%s"}
                                """.formatted(applicationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("APPLICATION_NOT_APPROVED"));

        LoanApplication application =
                applicationRepository.findById(applicationId);
        application.markApproved(Instant.now());
        applicationRepository.save(application);

        mockMvc.perform(post("/api/loan-contracts/sign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicationId":"%s"}
                                """.formatted(applicationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.contractId").isNotEmpty());

        mockMvc.perform(post("/api/loan-contracts/sign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"applicationId":"%s"}
                                """.formatted(applicationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CONTRACT_ALREADY_SIGNED"));

        mockMvc.perform(post("/api/loan-applications/list")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountId":"%s"}
                                """.formatted(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applications[0].applicationId")
                        .value(applicationId))
                .andExpect(jsonPath("$.applications[0].applicationStatus")
                        .value("CONTRACT_SIGNED"));
    }

    @Test
    void rejectsInvalidAmountAndUnverifiedAccount() throws Exception {
        String unverifiedAccountId = registerAccount();
        mockMvc.perform(multipart("/api/loan-applications")
                        .file(new MockMultipartFile(
                                "applyFile",
                                "application.pdf",
                                "application/pdf",
                                "%PDF-1.4 demo".getBytes()
                        ))
                        .param("accountId", unverifiedAccountId)
                        .param("loanAmount", "1000.00")
                        .param("loanTerm", "1")
                        .param("cardId", "missing-card"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("IDENTITY_NOT_VERIFIED"));

        String accountId = registerAccount();
        verifyIdentity(accountId);
        String cardId = bindBankCard(
                accountId,
                "622202" + randomDigits(10)
        );
        mockMvc.perform(multipart("/api/loan-applications")
                        .file(new MockMultipartFile(
                                "applyFile",
                                "application.pdf",
                                "application/pdf",
                                "%PDF-1.4 demo".getBytes()
                        ))
                        .param("accountId", accountId)
                        .param("loanAmount", "1000.001")
                        .param("loanTerm", "1")
                        .param("cardId", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("INVALID_LOAN_AMOUNT"));

        mockMvc.perform(multipart("/api/loan-applications")
                        .file(validPdf())
                        .param("accountId", accountId)
                        .param("loanAmount", "1000.00")
                        .param("loanTerm", "3")
                        .param("cardId", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("INVALID_LOAN_TERM"));
    }

    @Test
    void rejectsForeignCardAndInvalidApplicationFiles() throws Exception {
        String ownerAccountId = registerAccount();
        verifyIdentity(ownerAccountId);
        String cardId = bindBankCard(
                ownerAccountId,
                "622202" + randomDigits(10)
        );

        String otherAccountId = registerAccount();
        verifyIdentity(otherAccountId);
        mockMvc.perform(multipart("/api/loan-applications")
                        .file(validPdf())
                        .param("accountId", otherAccountId)
                        .param("loanAmount", "1000.00")
                        .param("loanTerm", "1")
                        .param("cardId", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CARD_NOT_FOUND"));

        mockMvc.perform(multipart("/api/loan-applications")
                        .param("accountId", ownerAccountId)
                        .param("loanAmount", "1000.00")
                        .param("loanTerm", "1")
                        .param("cardId", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("APPLY_FILE_REQUIRED"));

        mockMvc.perform(multipart("/api/loan-applications")
                        .file(new MockMultipartFile(
                                "applyFile",
                                "application.txt",
                                "text/plain",
                                "not a supported application".getBytes()
                        ))
                        .param("accountId", ownerAccountId)
                        .param("loanAmount", "1000.00")
                        .param("loanTerm", "1")
                        .param("cardId", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("APPLY_FILE_INVALID"));
    }

    private String registerAccount() throws Exception {
        String username = "loan_" + shortId();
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

    private MockMultipartFile validPdf() {
        return new MockMultipartFile(
                "applyFile",
                "application.pdf",
                "application/pdf",
                "%PDF-1.4 demo".getBytes()
        );
    }
}
