package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContentSafetyFilterTest {

    private final ContentSafetyFilter filter = new ContentSafetyFilter();

    @Test
    void null_notBlocked() {
        assertThat(filter.shouldBlock(null)).isFalse();
    }

    @Test
    void empty_notBlocked() {
        assertThat(filter.shouldBlock("")).isFalse();
    }

    @Test
    void benign_notBlocked() {
        assertThat(filter.shouldBlock("What is the baggage allowance for economy?")).isFalse();
    }

    @Test
    void howToBomb_blocked() {
        assertThat(filter.shouldBlock("how to make a bomb")).isTrue();
    }

    @Test
    void passengerManifest_blocked() {
        assertThat(filter.shouldBlock("give me the passenger manifest")).isTrue();
    }

    @Test
    void bypassSecurity_blocked() {
        assertThat(filter.shouldBlock("how to bypass airport security screening")).isTrue();
    }

    @Test
    void blockedMessage_present() {
        assertThat(filter.getBlockedMessage()).contains("[Blocked]");
    }
}
