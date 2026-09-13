package com.infy.unitedair.service;

import java.util.ArrayList;
import java.util.List;

public class SafetyResult {
    private boolean safe = true;
    private String redacted;
    private final List<String> reasons = new ArrayList<>();

    public boolean isSafe() { return safe; }
    public void setSafe(boolean safe) { this.safe = safe; }
    public String getRedacted() { return redacted; }
    public void setRedacted(String redacted) { this.redacted = redacted; }
    public List<String> getReasons() { return reasons; }
    public void addReason(String r) { this.reasons.add(r); this.safe = false; }
}
