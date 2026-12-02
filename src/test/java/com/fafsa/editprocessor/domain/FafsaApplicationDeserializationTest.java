package com.fafsa.editprocessor.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import tools.jackson.databind.json.JsonMapper;

class FafsaApplicationDeserializationTest {

    private static final String VALID = "valid-application.json";
    private static final String INVALID = "invalid-application.json";

    private final JsonMapper mapper = JsonMapper.builder().build();

    @ParameterizedTest
    @ValueSource(strings = {VALID, INVALID})
    void sampleDeserializesWithoutError(String sample) throws IOException {
        FafsaApplication application = read(sample);

        assertThat(application).isNotNull();
        assertThat(application.studentInfo()).isNotNull();
    }

    @Test
    void invalidSampleKeepsBadValuesAndLeavesMissingFieldsNull() throws IOException {
        FafsaApplication application = read(INVALID);

        assertThat(application.studentInfo().ssn()).isEqualTo("invalid");
        assertThat(application.stateOfResidence()).isEqualTo("XX");
        assertThat(application.income().parentIncome()).isNull();
        assertThat(application.spouseInfo()).isNull();
    }

    @Test
    void invalidSampleIsDependentAndMarried() throws IOException {
        FafsaApplication application = read(INVALID);

        assertThat(application.isDependent()).isTrue();
        assertThat(application.isMarried()).isTrue();
    }

    @Test
    void validSampleIsDependentAndNotMarried() throws IOException {
        FafsaApplication application = read(VALID);

        assertThat(application.isDependent()).isTrue();
        assertThat(application.isMarried()).isFalse();
    }

    private FafsaApplication read(String sample) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/samples/" + sample)) {
            assertThat(in).as("sample %s on the test classpath", sample).isNotNull();
            return mapper.readValue(in, FafsaApplication.class);
        }
    }
}
