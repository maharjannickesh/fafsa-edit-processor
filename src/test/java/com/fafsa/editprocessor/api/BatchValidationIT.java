package com.fafsa.editprocessor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class BatchValidationIT {

    private static final String BATCH = "/api/v1/applications/validate/batch";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void mixedBatchReturnsOneReportPerApplicationInOrder() throws Exception {
        String batch = "[" + sample("valid-application.json") + "," + sample("invalid-application.json") + ","
                + sample("married-dependent-application.json") + "]";

        String response = postBatch(batch)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.results", hasSize(3)))
                .andExpect(jsonPath("$.results[*].index", contains(0, 1, 2)))
                .andExpect(jsonPath("$.results[*].report.status",
                        contains("VALID", "INVALID", "VALID_WITH_WARNINGS")))
                .andExpect(jsonPath("$.results[0].report.results", hasSize(9)))
                .andExpect(jsonPath("$.statusCounts.VALID").value(1))
                .andExpect(jsonPath("$.statusCounts.INVALID").value(1))
                .andExpect(jsonPath("$.statusCounts.VALID_WITH_WARNINGS").value(1))
                .andExpect(jsonPath("$.statusCounts.REVIEW_REQUIRED").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        // 123456789 is not checked here: the SSN format message for the invalid item quotes it as an example.
        assertThat(response).doesNotContain("987654321").doesNotContain("111223333");
    }

    @Test
    void repeatedStatusesAreCounted() throws Exception {
        String valid = sample("valid-application.json");

        postBatch("[" + valid + "," + valid + "," + sample("invalid-application.json") + "]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.statusCounts.VALID").value(2))
                .andExpect(jsonPath("$.statusCounts.INVALID").value(1));
    }

    @Test
    void emptyBatchIsABadRequest() throws Exception {
        assertInvalidBatch(postBatch("[]"), "Batch must contain at least one application");
    }

    @Test
    void nullElementIsABadRequestNamingItsIndex() throws Exception {
        assertInvalidBatch(postBatch("[" + sample("valid-application.json") + ", null]"),
                "Batch contains a null application at index 1");
    }

    @Test
    void nonArrayBodyIsAMalformedRequest() throws Exception {
        postBatch(sample("valid-application.json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Nested
    @TestPropertySource(properties = "edits.batch.max-size=2")
    class WithMaxSizeOfTwo {

        @Test
        void batchOverTheLimitIsABadRequest() throws Exception {
            String valid = sample("valid-application.json");

            assertInvalidBatch(postBatch("[" + valid + "," + valid + "," + valid + "]"),
                    "Batch exceeds maximum size of 2");
        }

        @Test
        void batchAtTheLimitIsAccepted() throws Exception {
            String valid = sample("valid-application.json");

            postBatch("[" + valid + "," + valid + "]")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.count").value(2));
        }
    }

    private static void assertInvalidBatch(ResultActions result, String detail) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid batch"))
                .andExpect(jsonPath("$.detail").value(detail));
    }

    private ResultActions postBatch(String json) throws Exception {
        return mockMvc.perform(post(BATCH)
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
