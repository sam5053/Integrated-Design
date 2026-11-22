package com.project.loan.c01.registration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AccountRegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registersAccountThroughRestApi() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String requestBody = requestBody(
                "user_" + suffix,
                "138" + suffix
        );

        mockMvc.perform(post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").isNotEmpty())
                .andExpect(jsonPath("$.realNameStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.registrationStatus").value("SUCCESS"));
    }

    @Test
    void returnsBusinessStatusForDuplicateUsername() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String requestBody = requestBody(
                "duplicate_" + suffix,
                "139" + suffix
        );

        mockMvc.perform(post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationStatus")
                        .value("USERNAME_ALREADY_EXISTS"));
    }

    @Test
    void rejectsBlankRequiredField() throws Exception {
        String requestBody = """
                {
                  "username": " ",
                  "password": "123456",
                  "phone": "13700000000"
                }
                """;

        mockMvc.perform(post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private String requestBody(String username, String phone) {
        return """
                {
                  "username": "%s",
                  "password": "123456",
                  "phone": "%s"
                }
                """.formatted(username, phone);
    }
}
