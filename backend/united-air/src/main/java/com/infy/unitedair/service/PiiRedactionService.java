package com.infy.unitedair.service;

public interface PiiRedactionService {
    /**
     * Redacts PII from the input text according to NFR table 4.1.6.
     * Returns the redacted text.
     */
    String redact(String text);
}
