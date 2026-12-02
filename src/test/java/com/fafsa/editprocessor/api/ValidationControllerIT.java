package com.fafsa.editprocessor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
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

    private static final String E001 = "E001_STUDENT_MIN_AGE";
    private static final String E002 = "E002_SSN_FORMAT";
    private static final String E003 = "E003_DEPENDENT_PARENT_INCOME";
    private static final String E004 = "E004_INCOME_NON_NEGATIVE";
    private static final String E005 = "E005_HOUSEHOLD_COLLEGE_COUNT";
    private static final String E006 = "E006_STATE_CODE";
    private static final String E007 = "E007_MARRIED_SPOUSE_INFO";
    private static final String E008 = "E008_MARRIED_DEPENDENT_CONSISTENCY";
    private static final String E009 = "E009_STATUS_VALUES";

    private static final String ALL_IDS = "$.results[*].ruleId";
    private static final String REJECT_FAILURES =
            "$.results[?(@.outcome == 'FAILED' && @.severity == 'REJECT')].ruleId";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void validSamplePassesEveryApplicableRule() throws Exception {
        validate(sample("valid-application.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VALID"))
                .andExpect(jsonPath(ALL_IDS, contains(E001, E002, E003, E004, E005, E006, E007, E008, E009)))
                .andExpect(jsonPath(idsWithOutcome("NOT_APPLICABLE"), containsInAnyOrder(E007, E008)))
                .andExpect(jsonPath(idsWithOutcome("PASSED"),
                        containsInAnyOrder(E001, E002, E003, E004, E005, E006, E009)))
                .andExpect(jsonPath("$.summary.evaluated").value(9))
                .andExpect(jsonPath("$.summary.passed").value(7))
                .andExpect(jsonPath("$.summary.notApplicable").value(2))
                .andExpect(jsonPath("$.summary.failed").value(0));
    }

    @Test
    void invalidSampleHasSevenRejectFailuresAndOneWarning() throws Exception {
        validate(sample("invalid-application.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVALID"))
                .andExpect(jsonPath(ALL_IDS, hasSize(9)))
                .andExpect(jsonPath(REJECT_FAILURES,
                        containsInAnyOrder(E001, E002, E003, E004, E005, E006, E007)))
                .andExpect(jsonPath(idsWithOutcome("FAILED"),
                        containsInAnyOrder(E001, E002, E003, E004, E005, E006, E007, E008)))
                .andExpect(jsonPath(rule(E008) + ".severity", contains("WARNING")))
                .andExpect(jsonPath(rule(E009) + ".outcome", contains("PASSED")))
                .andExpect(jsonPath(rule(E002) + ".violations[*].field", hasItem("studentInfo.ssn")))
                .andExpect(jsonPath("$.summary.failed").value(8))
                .andExpect(jsonPath("$.summary.passed").value(1));
    }

    @Test
    void marriedDependentSampleIsValidWithWarnings() throws Exception {
        validate(sample("married-dependent-application.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VALID_WITH_WARNINGS"))
                .andExpect(jsonPath(ALL_IDS, hasSize(9)))
                .andExpect(jsonPath(idsWithOutcome("FAILED"), contains(E008)))
                .andExpect(jsonPath(rule(E008) + ".severity", contains("WARNING")))
                .andExpect(jsonPath(idsWithOutcome("PASSED"),
                        containsInAnyOrder(E001, E002, E003, E004, E005, E006, E007, E009)));
    }

    @Test
    void responseNeverContainsASubmittedSsn() throws Exception {
        String valid = validate(sample("valid-application.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String marriedDependent = validate(sample("married-dependent-application.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(valid).isNotBlank().doesNotContain("123456789");
        assertThat(marriedDependent).isNotBlank().doesNotContain("987654321").doesNotContain("111223333");
    }

    @Test
    void emptyBodyIsABadRequest() throws Exception {
        mockMvc.perform(post(VALIDATE).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    private static String rule(String id) {
        return "$.results[?(@.ruleId == '" + id + "')]";
    }

    private static String idsWithOutcome(String outcome) {
        return "$.results[?(@.outcome == '" + outcome + "')].ruleId";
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
