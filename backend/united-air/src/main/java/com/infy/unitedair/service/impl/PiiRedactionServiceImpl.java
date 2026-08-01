package com.infy.unitedair.service.impl;

import com.infy.unitedair.service.PiiRedactionService;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class PiiRedactionServiceImpl implements PiiRedactionService {

    // A PNR is 6 alphanumerics containing at least one digit (e.g. B6X9K2, PNR001).
    // Requiring a digit avoids redacting plain uppercase words like REFUND / CANCEL / TICKET.
    private static final Pattern PNR_PATTERN = Pattern.compile("\\b(?=[A-Z0-9]{6}\\b)(?=[A-Z0-9]*[0-9])[A-Z0-9]{6}\\b");
    private static final Pattern CARD_PATTERN = Pattern.compile("(?:\\b\\d{4}[ -]?){3}\\d{4}\\b");
    private static final Pattern PASSPORT_PATTERN = Pattern.compile("\\b[Pp]\\d{7}\\b");
    private static final Pattern FFP_PATTERN = Pattern.compile("\\b[A-Z]{2}-?\\d{6,9}\\b");
    private static final Pattern AADHAAR_PATTERN = Pattern.compile("\\b\\d{4}[ -]?\\d{4}[ -]?\\d{4}\\b");
    private static final Pattern PAN_PATTERN = Pattern.compile("\\b[A-Z]{5}\\d{4}[A-Z]\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\+(?:\\d[ -]?){7,15}|\\b\\d{10}\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern DOB_PATTERN = Pattern.compile("\\b\\d{2}[\\/\\-]\\d{2}[\\/\\-]\\d{4}\\b");
    private static final Pattern ADDRESS_HEURISTIC = Pattern.compile("\\d+[,\\\\s].{5,40}(Street|St|Place|Road|Rd|Nehru|Colony|Avenue|Ave|Lane|Ln)?", Pattern.CASE_INSENSITIVE);

    @Override
    public String redact(String text) {
        if (text == null || text.isEmpty()) return text;

        String redacted = text;

        redacted = PNR_PATTERN.matcher(redacted).replaceAll("[AIR-PNR-REDACTED]");
        redacted = CARD_PATTERN.matcher(redacted).replaceAll("[AIR-CARD-NO-REDACTED]");
        redacted = PASSPORT_PATTERN.matcher(redacted).replaceAll("[AIR-PASSPORT-NO-REDACTED]");
        redacted = FFP_PATTERN.matcher(redacted).replaceAll("[AIR-FFP-ID-REDACTED]");
        redacted = AADHAAR_PATTERN.matcher(redacted).replaceAll("[AADHAAR-REDACTED]");
        redacted = PAN_PATTERN.matcher(redacted).replaceAll("[PAN-REDACTED]");
        redacted = PHONE_PATTERN.matcher(redacted).replaceAll("[PHONE-REDACTED]");
        redacted = EMAIL_PATTERN.matcher(redacted).replaceAll("[EMAIL-REDACTED]");
        redacted = DOB_PATTERN.matcher(redacted).replaceAll("[DOB-REDACTED]");
        redacted = ADDRESS_HEURISTIC.matcher(redacted).replaceAll("[ADDRESS-REDACTED]");

        return redacted;
    }
}
