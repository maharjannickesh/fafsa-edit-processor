package com.fafsa.editprocessor.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class RuleParametersTest {

    @Test
    void defaultsReturnedWhenKeyAbsent() {
        RuleParameters parameters = RuleParameters.empty();

        assertThat(parameters.getInt("minAge", 14)).isEqualTo(14);
        assertThat(parameters.getStringSet("states", Set.of("CA"))).containsExactly("CA");
    }

    @Test
    void validIntIsParsed() {
        RuleParameters parameters = new RuleParameters(Map.of("minAge", "16"));

        assertThat(parameters.getInt("minAge", 14)).isEqualTo(16);
    }

    @Test
    void invalidIntThrowsNamingTheKey() {
        RuleParameters parameters = new RuleParameters(Map.of("minAge", "sixteen"));

        assertThatIllegalStateException()
                .isThrownBy(() -> parameters.getInt("minAge", 14))
                .withMessageContaining("minAge");
    }

    @Test
    void stringSetIsSplitTrimmedAndEmptyEntriesDropped() {
        RuleParameters parameters = new RuleParameters(Map.of("states", " CA, NY ,,TX, "));

        Set<String> states = parameters.getStringSet("states", Set.of());

        assertThat(states).containsExactlyInAnyOrder("CA", "NY", "TX");
        assertThatThrownBy(() -> states.add("FL")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void nullMapBecomesEmpty() {
        assertThat(new RuleParameters(null).values()).isEmpty();
    }
}
