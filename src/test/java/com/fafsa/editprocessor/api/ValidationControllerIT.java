package com.fafsa.editprocessor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ValidationControllerIT {

    private static final String VALIDATE = "/api/v1/applications/validate";
    private static final String SSN_RULE = "$.results[?(@.ruleId == 'E002_SSN_FORMAT')]";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validSampleIsValidAndPassesTheSsnRule() throws Exception {
        validate(sample("valid-application.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VALID"))
                .andExpect(jsonPath(SSN_RULE + ".outcome").value("PASSED"));
    }

    @Test
    void invalidSampleIsInvalidWithAnSsnViolation() throws Exception {
        validate(sample("invalid-application.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVALID"))
                .andExpect(jsonPath(SSN_RULE + ".outcome").value("FAILED"))
                .andExpect(jsonPath(SSN_RULE + ".violations[*].field").value("studentInfo.ssn"));
    }

    @Test
    void responseNeverContainsTheSubmittedSsn() throws Exception {
        String body = validate(sample("valid-application.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).isNotBlank().doesNotContain("123456789");
    }

    @Test
    void emptyBodyIsABadRequest() throws Exception {
        mockMvc.perform(post(VALIDATE).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    private ResultActions validate(String json) throws Exception {
        return mockMvc.perform(post(VALIDATE)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String sample(String name) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/samples/" + name)) {
            assertThat(in).as("sample %s on the test classpath", name).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
