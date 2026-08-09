package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BiasCheckerTest {

    private final BiasChecker checker = new BiasChecker();

    @Test
    void null_noBias() {
        assertThat(checker.hasPotentialBias(null)).isFalse();
    }

    @Test
    void empty_noBias() {
        assertThat(checker.hasPotentialBias("")).isFalse();
    }

    @Test
    void clean_noBias() {
        assertThat(checker.hasPotentialBias("The flight attendant helped us")).isFalse();
        assertThat(checker.checkBias("The flight attendant helped us")).isEqualTo("No bias detected");
    }

    @Test
    void detectsBiasedTerm() {
        assertThat(checker.hasPotentialBias("the stewardess served food")).isTrue();
    }

    @Test
    void checkBias_reportsSuggestion() {
        String report = checker.checkBias("the stewardess served food");
        assertThat(report).contains("Potential bias found")
                .contains("stewardess")
                .contains("flight attendant");
    }
}
