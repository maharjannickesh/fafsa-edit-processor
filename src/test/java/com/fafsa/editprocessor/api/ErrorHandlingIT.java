package com.fafsa.editprocessor.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ErrorHandlingIT {

    private static final String VALIDATE = "/api/v1/applications/validate";
    private static final String DETAIL =
            "Request body is missing, is not valid JSON, or contains a value of the wrong type.";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"studentInfo\":",
            "{\"household\": {\"numberInHousehold\": \"two\"}}",
            "{\"income\": {\"studentIncome\": \"lots\"}}",
            "not json at all",
            "[]"
    })
    void malformedBodyIsABadRequestProblem(String body) throws Exception {
        assertMalformed(postJson(body));
    }

    @Test
    void emptyBodyIsABadRequestProblem() throws Exception {
        assertMalformed(mockMvc.perform(post(VALIDATE).contentType(MediaType.APPLICATION_JSON)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"studentInfo\": {\"ssn\":\"123456789\"}, \"household\": {\"numberInHousehold\": \"two\"}}",
            "{\"studentInfo\": {\"ssn\":\"123456789\"",
            "{\"household\": {\"numberInHousehold\": \"123456789x\"}}"
    })
    void malformedBodyNeverEchoesSubmittedData(String body) throws Exception {
        String response = assertMalformed(postJson(body)).andReturn().getResponse().getContentAsString();

        assertThat(response).doesNotContain("123456789").doesNotContain("two");
    }

    @Test
    void unsupportedContentTypeIs415() throws Exception {
        mockMvc.perform(post(VALIDATE).contentType(MediaType.TEXT_PLAIN).content("{}"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void wrongMethodIs405() throws Exception {
        mockMvc.perform(get(VALIDATE)).andExpect(status().isMethodNotAllowed());
    }

    private ResultActions postJson(String body) throws Exception {
        return mockMvc.perform(post(VALIDATE).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static ResultActions assertMalformed(ResultActions result) throws Exception {
        return result
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Malformed request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(DETAIL));
    }
}
