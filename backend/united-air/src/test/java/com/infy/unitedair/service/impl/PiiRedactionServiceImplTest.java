package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiRedactionServiceImplTest {

    private final PiiRedactionServiceImpl service = new PiiRedactionServiceImpl();

    @Test
    void null_returnedAsIs() {
        assertThat(service.redact(null)).isNull();
    }

    @Test
    void empty_returnedAsIs() {
        assertThat(service.redact("")).isEmpty();
    }

    @Test
    void redactsPnr() {
        assertThat(service.redact("My booking is PNR001")).contains("[AIR-PNR-REDACTED]");
    }

    @Test
    void redactsCard() {
        assertThat(service.redact("card 4111 1111 1111 1111")).contains("[AIR-CARD-NO-REDACTED]");
    }

    @Test
    void redactsPassport() {
        assertThat(service.redact("passport P1234567")).contains("[AIR-PASSPORT-NO-REDACTED]");
    }

    @Test
    void redactsEmail() {
        assertThat(service.redact("mail me at john@example.com")).contains("[EMAIL-REDACTED]");
    }

    @Test
    void redactsPhone() {
        assertThat(service.redact("call 9876543210")).contains("[PHONE-REDACTED]");
    }

    @Test
    void redactsAadhaar() {
        assertThat(service.redact("aadhaar 1234 5678 9012")).contains("[AADHAAR-REDACTED]");
    }

    @Test
    void redactsDob() {
        assertThat(service.redact("dob 01/01/1990")).contains("[DOB-REDACTED]");
    }

    @Test
    void plainWords_notRedactedAsPnr() {
        assertThat(service.redact("REFUND")).isEqualTo("REFUND");
    }
}
