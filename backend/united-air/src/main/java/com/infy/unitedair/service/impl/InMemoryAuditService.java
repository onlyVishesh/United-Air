package com.infy.unitedair.service.impl;

import com.infy.unitedair.model.AuditLogEntry;
import com.infy.unitedair.service.AuditService;
import com.infy.unitedair.service.PiiRedactionService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory, thread-safe audit trail. Keeps the most recent {@value #MAX_ENTRIES}
 * entries so the audit endpoint works out-of-the-box without a database table.
 * Swap for a JPA-backed implementation to persist across restarts.
 */
@Service
public class InMemoryAuditService implements AuditService {

    private static final int MAX_ENTRIES = 5000;

    private final ConcurrentLinkedDeque<AuditLogEntry> entries = new ConcurrentLinkedDeque<>();
    private final AtomicLong idSequence = new AtomicLong(1000);
    private final PiiRedactionService piiRedactionService;

    public InMemoryAuditService(PiiRedactionService piiRedactionService) {
        this.piiRedactionService = piiRedactionService;
    }

    @Override
    public void record(String sessionId, String toolName, String toolInput, String toolOutput,
                       String actorRole, String pnr) {
        AuditLogEntry entry = new AuditLogEntry();
        entry.setId(idSequence.incrementAndGet());
        entry.setSessionId(sessionId);
        entry.setToolName(toolName);
        entry.setToolInput(piiRedactionService.redact(toolInput));
        entry.setToolOutput(piiRedactionService.redact(toolOutput));
        entry.setActorRole(actorRole);
        entry.setPnr(piiRedactionService.redact(pnr));

        entries.addFirst(entry);
        while (entries.size() > MAX_ENTRIES) {
            entries.pollLast();
        }
    }

    @Override
    public List<AuditLogEntry> query(String sessionId, String toolName, String fromDate, String toDate) {
        List<AuditLogEntry> result = new ArrayList<>();
        for (AuditLogEntry entry : entries) {
            if (sessionId != null && !sessionId.equals(entry.getSessionId())) {
                continue;
            }
            if (toolName != null && !toolName.equalsIgnoreCase(entry.getToolName())) {
                continue;
            }
            if (fromDate != null && entry.getTimestamp().compareTo(fromDate) < 0) {
                continue;
            }
            if (toDate != null && entry.getTimestamp().compareTo(toDate) > 0) {
                continue;
            }
            result.add(entry);
        }
        return result;
    }

    @Override
    public int deleteBySessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return 0;
        }
        int before = entries.size();
        entries.removeIf(e -> sessionId.equals(e.getSessionId()));
        int after = entries.size();
        return Math.max(0, before - after);
    }
}
