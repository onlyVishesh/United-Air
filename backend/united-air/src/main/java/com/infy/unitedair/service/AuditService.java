package com.infy.unitedair.service;

import com.infy.unitedair.model.AuditLogEntry;

import java.util.List;

/**
 * Records every tool invocation for traceability and exposes a filtered query
 * for the admin audit endpoint. Implementations must redact PII before storing.
 */
public interface AuditService {

    /**
     * Record a tool invocation. Input/output/pnr are redacted by the implementation.
     *
     * @param sessionId  session the tool ran under (may be {@code null})
     * @param toolName   name of the invoked tool
     * @param toolInput  raw tool input (will be redacted)
     * @param toolOutput raw tool output (will be redacted)
     * @param actorRole  actor role, e.g. "PASSENGER"
     * @param pnr        PNR if applicable (will be redacted)
     */
    void record(String sessionId, String toolName, String toolInput, String toolOutput,
                String actorRole, String pnr);

    /**
     * Query audit logs with optional filters. Null filters are ignored.
     */
    List<AuditLogEntry> query(String sessionId, String toolName, String fromDate, String toDate);

    /**
     * Delete audit logs for a session id.
     *
     * @return number of deleted entries
     */
    int deleteBySessionId(String sessionId);
}
