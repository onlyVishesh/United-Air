package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.infy.unitedair.model.AuditLogEntry;

class InMemoryAuditServiceTest {

    private InMemoryAuditService service;

    @BeforeEach
    void setUp() {
        service = new InMemoryAuditService(new PiiRedactionServiceImpl());
    }

    @Test
    void record_redactsAndStores() {
        service.record("s1", "Tool", "input PNR001", "output a@b.com", "PASSENGER", "PNR001");
        List<AuditLogEntry> all = service.query(null, null, null, null);
        assertThat(all).hasSize(1);
        AuditLogEntry e = all.get(0);
        assertThat(e.getToolInput()).contains("[AIR-PNR-REDACTED]");
        assertThat(e.getToolOutput()).contains("[EMAIL-REDACTED]");
        assertThat(e.getPnr()).contains("[AIR-PNR-REDACTED]");
    }

    @Test
    void query_filtersBySession() {
        service.record("s1", "T", "i", "o", "R", null);
        service.record("s2", "T", "i", "o", "R", null);
        assertThat(service.query("s1", null, null, null)).hasSize(1);
    }

    @Test
    void query_filtersByToolName() {
        service.record("s1", "Alpha", "i", "o", "R", null);
        service.record("s1", "Beta", "i", "o", "R", null);
        assertThat(service.query(null, "alpha", null, null)).hasSize(1);
    }

    @Test
    void query_filtersByDateRange() {
        service.record("s1", "T", "i", "o", "R", null);
        assertThat(service.query(null, null, "9999-01-01T00:00:00Z", null)).isEmpty();
        assertThat(service.query(null, null, null, "1900-01-01T00:00:00Z")).isEmpty();
    }

    @Test
    void deleteBySessionId_removes() {
        service.record("s1", "T", "i", "o", "R", null);
        service.record("s2", "T", "i", "o", "R", null);
        assertThat(service.deleteBySessionId("s1")).isEqualTo(1);
        assertThat(service.query("s1", null, null, null)).isEmpty();
    }

    @Test
    void deleteBySessionId_blank_returnsZero() {
        assertThat(service.deleteBySessionId("  ")).isZero();
        assertThat(service.deleteBySessionId(null)).isZero();
    }
}
