package com.fafsa.editprocessor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "edits.rules[E006_STATE_CODE].enabled=false")
@AutoConfigureMockMvc
class DisabledRuleIT {

    private static final String E006 = "E006_STATE_CODE";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void disabledRuleProducesNoResult() throws Exception {
        String invalidSample;
        try (InputStream in = getClass().getResourceAsStream("/samples/invalid-application.json")) {
            assertThat(in).isNotNull();
            invalidSample = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        mockMvc.perform(post("/api/v1/applications/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidSample))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVALID"))
                .andExpect(jsonPath("$.results", hasSize(8)))
                .andExpect(jsonPath("$.results[*].ruleId", not(hasItem(E006))))
                .andExpect(jsonPath("$.summary.evaluated").value(8));
    }

    @Test
    void disabledRuleIsStillListedAsDisabled() throws Exception {
        mockMvc.perform(get("/api/v1/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rules", hasSize(9)))
                .andExpect(jsonPath("$.rules[?(@.id == '" + E006 + "')].enabled", contains(false)))
                .andExpect(jsonPath("$.rules[?(@.enabled == false)]", hasSize(1)));
    }
}
