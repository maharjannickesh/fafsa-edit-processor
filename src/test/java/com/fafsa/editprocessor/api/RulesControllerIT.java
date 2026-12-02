package com.fafsa.editprocessor.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RulesControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsTheActiveRuleSet() throws Exception {
        mockMvc.perform(get("/api/v1/rules").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ruleSetVersion").value("2026-27.1"))
                .andExpect(jsonPath("$.rules", hasSize(9)))
                .andExpect(jsonPath("$.rules[*].id", contains(
                        "E001_STUDENT_MIN_AGE", "E002_SSN_FORMAT", "E003_DEPENDENT_PARENT_INCOME",
                        "E004_INCOME_NON_NEGATIVE", "E005_HOUSEHOLD_COLLEGE_COUNT", "E006_STATE_CODE",
                        "E007_MARRIED_SPOUSE_INFO", "E008_MARRIED_DEPENDENT_CONSISTENCY", "E009_STATUS_VALUES")))
                .andExpect(jsonPath("$.rules[*].enabled", everyItem(is(true))))
                .andExpect(jsonPath("$.rules[?(@.id == 'E008_MARRIED_DEPENDENT_CONSISTENCY')].severity",
                        contains("WARNING")))
                .andExpect(jsonPath("$.rules[?(@.id == 'E002_SSN_FORMAT')].severity", contains("REJECT")))
                .andExpect(jsonPath("$.rules[?(@.id == 'E001_STUDENT_MIN_AGE')].parameters.min-age",
                        contains("14")));
    }
}
