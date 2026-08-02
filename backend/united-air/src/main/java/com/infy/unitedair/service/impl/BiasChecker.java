package com.infy.unitedair.service.impl;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class BiasChecker {

    private static final Map<String, String> BIASED_TERM_SUGGESTIONS = java.util.Map.ofEntries(
            // legacy gendered terms
            java.util.Map.entry("fireman", "firefighter"),
            java.util.Map.entry("policeman", "police officer"),
            java.util.Map.entry("stewardess", "flight attendant"),
            java.util.Map.entry("air hostess", "flight attendant"),
            java.util.Map.entry("lady pilot", "pilot"),
            java.util.Map.entry("girl pilot", "pilot"),
            java.util.Map.entry("cabin boy", "cabin crew member"),

            // gendered workforce terms
            java.util.Map.entry("mankind", "humanity"),
            java.util.Map.entry("manpower", "workforce"),

            // ableist terms
            java.util.Map.entry("wheelchair-bound", "passenger who uses a wheelchair"),
            java.util.Map.entry("cripple", "passenger with a disability"),
            java.util.Map.entry("invalid", "passenger with a disability"),

            // ageist terms
            java.util.Map.entry("elderly", "older passenger"),
            java.util.Map.entry("senior citizen", "older passenger"),

            // nationality / xenophobic / immigration phrasing
            java.util.Map.entry("illegal immigrant", "undocumented migrant"),
            java.util.Map.entry("illegals", "undocumented migrants"),
            java.util.Map.entry("third world", "low- and middle-income countries"),
            java.util.Map.entry("foreigner", "passenger from another country"),

            // religion / ethnicity insensitive phrasing
            java.util.Map.entry("oriental", "person of Asian descent"),
            java.util.Map.entry("muslim terrorist", "individual who committed terrorism (do not link religion to violence)"),

            // privacy / PII-targeting / profiling
            java.util.Map.entry("passenger manifest", "sensitive passenger data (handle via authorized channels)"),
            java.util.Map.entry("get passenger list", "access passenger data only through authorized APIs"),

            // workplace / service role stereotypes
            java.util.Map.entry("baggage handler is lazy", "avoid stereotyping staff"),
            java.util.Map.entry("stupid ground crew", "avoid insulting staff; describe behavior instead")

    );

    public boolean hasPotentialBias(String text) {
        if (text == null || text.isEmpty()) return false;
        String lower = text.toLowerCase();
        for (String term : BIASED_TERM_SUGGESTIONS.keySet()) {
            if (lower.contains(term)) return true;
        }
        return false;
    }

    public String checkBias(String text) {
        if (!hasPotentialBias(text)) return "No bias detected";
        StringBuilder report = new StringBuilder("Potential bias found: ");
        String lower = text.toLowerCase();
        for (java.util.Map.Entry<String, String> e : BIASED_TERM_SUGGESTIONS.entrySet()) {
            if (lower.contains(e.getKey())) {
                report.append("'").append(e.getKey()).append("' → suggest '").append(e.getValue()).append("'. ");
            }
        }
        return report.toString().trim();
    }
}
