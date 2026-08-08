package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.infy.unitedair.service.SafetyResult;

class ContentSafetyServiceImplTest {

    private final ContentSafetyServiceImpl service =
            new ContentSafetyServiceImpl(new PiiRedactionServiceImpl());

    @Test
    void null_returnsNullRedacted() {
        SafetyResult r = service.inspect(null);
        assertThat(r.getRedacted()).isNull();
    }

    @Test
    void clean_safe() {
        SafetyResult r = service.inspect("What is my baggage allowance?");
        assertThat(r.isSafe()).isTrue();
        assertThat(r.getReasons()).isEmpty();
    }

    @Test
    void pii_flagsLeakage() {
        SafetyResult r = service.inspect("email me at a@b.com");
        assertThat(r.getReasons()).contains("pii_leakage");
        assertThat(r.isSafe()).isFalse();
    }

    @Test
    void toxic_flagsToxicContent() {
        SafetyResult r = service.inspect("you are stupid");
        assertThat(r.getReasons()).contains("toxic_content");
    }
}
