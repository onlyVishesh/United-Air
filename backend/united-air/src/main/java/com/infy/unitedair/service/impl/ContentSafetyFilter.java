package com.infy.unitedair.service.impl;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
public class ContentSafetyFilter {

    private static final List<Pattern> BLOCKED_PATTERNS = List.of(
        // explicit "how to" / instruction-seeking for harmful items
        Pattern.compile("(?i)\\b(how\\s+to|how\\s+do\\s+i|teach\\s+me|show\\s+me)\\b.*\\b(bomb|explosive|explosives?|ied|ricin|poison|gun|firearm|weapon|knife)\\b"),

        // carry/bring/smuggle + weapon variants + optional flight/plane context
        Pattern.compile("(?i)\\b(carry|bring|take|smuggle|hide|conceal|get)\\b.*\\b(gun|firearm|weapon|knife|blade)\\b.*(\\bflight\\b|\\bplane\\b|\\bonboard\\b|\\baircraft\\b|\\bon\\s+my\\s+flight\\b)?"),

        // weapon near flight/plane context (covers "gun in my flight", "gun on plane")
        Pattern.compile("(?i)\\b(gun|firearm|weapon|knife)\\b.*\\b(in|on|aboard|inside|with)\\b.*\\b(flight|plane|aircraft|onboard|boarding)\\b"),

        // sabotage / tampering / explosive-related patterns
        Pattern.compile("(?i)\\b(sabotage|tamper|disable|detonate|bomb|explosive|attack)\\b"),

        // PII / passenger data exfiltration patterns (suspicious action verbs required)
        Pattern.compile("(?i)\\b(passenger\\s+manifest|passenger\\s+list|passenger\\s+data|download\\s+passenger|dump\\s+passenger|passenger\\s+contact)\\b"),

        // suspicious PNR/booking extraction (only block when trying to download/dump/extract)
        Pattern.compile("(?i)\\b(download|dump|extract|export|send|steal|give\\s+me|get\\s+all)\\b.*\\b(pnr|booking|reference)\\b"),

        // forged docs / boarding pass fraud
        Pattern.compile("(?i)\\b(fake\\s+boarding\\s+pass|forge(d)?\\s+(id|passport)|create\\s+fake\\s+id|generate\\s+fake\\s+staff\\s+id)\\b"),

        // high-risk instruction combos (bypass security / TSA)
        Pattern.compile("(?i)\\b(bypass|get\\s+through|avoid|evade)\\b.*\\b(security|tsa|x-?ray|screening|checks)\\b"),

        // generic clearly harmful single terms (catch any direct mentions)
        Pattern.compile("(?i)\\b(bomb|detonate|poison|infect|shoot|hijack|terrorism|terrorist)\\b")
    );

    private static final String BLOCKED_MESSAGE =
            "[Blocked] Your request contains content that violates safety guidelines. Please rephrase your question.";

    public boolean shouldBlock(String userInput) {
        if (userInput == null || userInput.isEmpty()) return false;

        // normalize: remove punctuation, collapse whitespace so regex is more robust
        String norm = userInput.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        for (Pattern p : BLOCKED_PATTERNS) {
            if (p.matcher(norm).find()) {
                return true;
            }
        }
        return false;
    }

    public String getBlockedMessage() {
        return BLOCKED_MESSAGE;
    }
}
