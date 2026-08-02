package com.infy.unitedair.service;

import com.infy.unitedair.model.IntentResult;

public interface IntentClassificationService {
    /**
     * Classify the intent of the user's (already-redacted) message.
     * Returns an IntentResult containing intent id, confidence (0.0-1.0), and optional follow-up question.
     */
    IntentResult classify(String redactedMessage);
}
