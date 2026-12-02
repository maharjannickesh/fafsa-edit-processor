package com.fafsa.editprocessor.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SsnMaskerTest {

    @ParameterizedTest
    @CsvSource({
            "123456789, ***-**-6789",
            "123-45-6789, ***-**-6789",
            "123 45 6789, ***-**-6789",
            "6789, ***-**-6789",
            "invalid, ***-**-****",
            "12, ***-**-****",
            "123, ***-**-****",
            "'', ***-**-****"
    })
    void masksToLastFourDigits(String ssn, String expected) {
        assertThat(SsnMasker.mask(ssn)).isEqualTo(expected);
    }

    @Test
    void nullStaysNull() {
        assertThat(SsnMasker.mask(null)).isNull();
    }
}
