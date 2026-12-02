package com.fafsa.editprocessor.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DomainToStringTest {

    @ParameterizedTest
    @ValueSource(strings = {"123456789", "123-45-6789"})
    void studentInfoMasksTheSsn(String ssn) {
        String text = new StudentInfo("Jane", "Smith", ssn, "2003-05-15").toString();

        assertThat(text).doesNotContain(ssn).doesNotContain("12345").contains("***-**-6789");
    }

    @Test
    void studentInfoOmitsTheDateOfBirth() {
        String text = new StudentInfo("Jane", "Smith", "123456789", "2003-05-15").toString();

        assertThat(text).doesNotContain("2003-05-15").doesNotContain("dateOfBirth").contains("Jane", "Smith");
    }

    @ParameterizedTest
    @ValueSource(strings = {"987654321", "987-65-4321"})
    void spouseInfoMasksTheSsn(String ssn) {
        String text = new SpouseInfo("Sam", "Doe", ssn).toString();

        assertThat(text).doesNotContain(ssn).doesNotContain("98765").contains("***-**-4321");
    }

    @Test
    void nullSsnDoesNotBreakToString() {
        assertThat(new StudentInfo("Jane", "Smith", null, null).toString()).contains("ssn=null");
        assertThat(new SpouseInfo("Sam", "Doe", null).toString()).contains("ssn=null");
    }

    @Test
    void applicationToStringInheritsTheMasking() {
        FafsaApplication application = new FafsaApplication(
                new StudentInfo("Jane", "Smith", "123456789", "2003-05-15"), "independent", "married",
                new SpouseInfo("Sam", "Smith", "987654321"), null, null, "CA");

        assertThat(application.toString())
                .doesNotContain("123456789").doesNotContain("987654321").doesNotContain("2003-05-15");
    }
}
