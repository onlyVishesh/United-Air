package com.infy.unitedair.service;

import com.infy.unitedair.model.RequestAuditEntry;

import java.util.List;

public interface RequestAuditService {
    RequestAuditEntry record(RequestAuditEntry entry);
    List<RequestAuditEntry> query(String sessionId);
    int deleteBySessionId(String sessionId);
}
