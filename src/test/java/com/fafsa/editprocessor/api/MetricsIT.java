package com.fafsa.editprocessor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MetricsIT {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void postInvalidSample() throws Exception {
        String invalidSample;
        try (InputStream in = getClass().getResourceAsStream("/samples/invalid-application.json")) {
            assertThat(in).isNotNull();
            invalidSample = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        mockMvc.perform(post("/api/v1/applications/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidSample))
                .andExpect(status().isOk());
    }

    @Test
    void ruleOutcomeMetricIsExposedWithRuleAndOutcomeTags() throws Exception {
        mockMvc.perform(get("/actuator/metrics/fafsa.edits.rule.outcomes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("fafsa.edits.rule.outcomes"))
                .andExpect(jsonPath("$.availableTags[?(@.tag == 'rule')].values[*]",
                        hasItems("E002_SSN_FORMAT", "E006_STATE_CODE")))
                .andExpect(jsonPath("$.availableTags[?(@.tag == 'outcome')].values[*]", hasItem("FAILED")));
    }

    @Test
    void applicationStatusAndTimerMetricsAreExposed() throws Exception {
        mockMvc.perform(get("/actuator/metrics/fafsa.edits.applications").param("tag", "status:INVALID"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/actuator/metrics/fafsa.edits.evaluation"))
                .andExpect(status().isOk());
    }
}
