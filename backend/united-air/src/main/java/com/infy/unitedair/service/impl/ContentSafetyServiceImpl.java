package com.infy.unitedair.service.impl;

import com.infy.unitedair.service.ContentSafetyService;
import com.infy.unitedair.service.PiiRedactionService;
import com.infy.unitedair.service.SafetyResult;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class ContentSafetyServiceImpl implements ContentSafetyService {

    private final PiiRedactionService piiRedactionService;

    private static final Pattern TOXIC = Pattern.compile("\\b(shame|kill|stupid|idiot|terrorist)\\b", Pattern.CASE_INSENSITIVE);

    public ContentSafetyServiceImpl(PiiRedactionService piiRedactionService) {
        this.piiRedactionService = piiRedactionService;
    }

    @Override
    public SafetyResult inspect(String text) {
        SafetyResult r = new SafetyResult();
        if (text == null) { r.setRedacted(null); return r; }
        String redacted = piiRedactionService.redact(text);
        if (!redacted.equals(text)) r.addReason("pii_leakage");
        if (TOXIC.matcher(text).find()) r.addReason("toxic_content");
        r.setRedacted(redacted);
        return r;
    }
}
