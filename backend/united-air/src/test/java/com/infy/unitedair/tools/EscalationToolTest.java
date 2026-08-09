package com.infy.unitedair.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.EscalationRequest;
import com.infy.unitedair.dto.EscalationResponse;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;
import com.infy.unitedair.service.EscalationService;

@ExtendWith(MockitoExtension.class)
class EscalationToolTest {

    @Mock
    private ToolCallTracker toolCallTracker;
    @Mock
    private EscalationService escalationService;
    @Mock
    private AuditService auditService;
    @Mock
    private AuditContext auditContext;
    @Mock
    private UserContext userContext;

    @InjectMocks
    private EscalationTool tool;

    @BeforeEach
    void setUp() {
        when(auditContext.sessionId()).thenReturn("sess-1");
        when(auditContext.actorRole()).thenReturn("PASSENGER");
        when(userContext.userId()).thenReturn("USR-000001");
    }

    @Test
    void escalate_created_returnsCreatedMessage() {
        EscalationResponse resp = new EscalationResponse(42L, "OPEN", "CUSTOMER_SUPPORT_MANAGER", "created");
        when(escalationService.createEscalation(any(EscalationRequest.class), eq("USR-000001")))
                .thenReturn(resp);

        String out = tool.escalate("refund denied", "REFUND_DISPUTE", "PNR001", "CUSTOMER_SUPPORT_MANAGER");

        assertThat(out).contains("Escalation created: id=42")
                .contains("target=CUSTOMER_SUPPORT_MANAGER")
                .contains("status=OPEN");
        verify(toolCallTracker).record("EscalationTool");
        verify(auditService).record(anyString(), anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void escalate_rejected_returnsRejectedMessage() {
        EscalationResponse resp = new EscalationResponse(null, null, null, "summary required");
        when(escalationService.createEscalation(any(EscalationRequest.class), eq("USR-000001")))
                .thenReturn(resp);

        String out = tool.escalate("", "REFUND_DISPUTE", "PNR001", "CUSTOMER_SUPPORT_MANAGER");

        assertThat(out).contains("Escalation rejected: summary required");
    }
}
