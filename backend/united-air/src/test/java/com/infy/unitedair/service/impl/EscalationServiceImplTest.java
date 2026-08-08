package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.infy.unitedair.dto.ChatMessageDto;
import com.infy.unitedair.dto.EscalationRequest;
import com.infy.unitedair.dto.EscalationResponse;
import com.infy.unitedair.entity.Escalation;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.EscalationRepository;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.SessionService;

@ExtendWith(MockitoExtension.class)
class EscalationServiceImplTest {

    @Mock
    private EscalationRepository escalationRepository;
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private SessionService sessionService;

    @InjectMocks
    private EscalationServiceImpl service;

    private UserAccount passenger;

    @BeforeEach
    void setUp() {
        passenger = new UserAccount();
        passenger.setUserId("USR-000001");
        passenger.setUsername("alice");
    }

    private EscalationRequest request() {
        EscalationRequest r = new EscalationRequest();
        r.setUserId("USR-000001");
        r.setSummary("refund denied unfairly");
        r.setIssueType("REFUND_DENIAL");
        return r;
    }

    private void stubSaveEchoesId() {
        when(escalationRepository.save(any(Escalation.class))).thenAnswer(inv -> {
            Escalation e = inv.getArgument(0);
            e.setEscalationId(99L);
            return e;
        });
    }

    @Test
    void nullRequest_rejected() {
        EscalationResponse r = service.createEscalation(null, "USR-000001");
        assertThat(r.getStatus()).isEqualTo("REJECTED");
        assertThat(r.getEscalationId()).isNull();
    }

    @Test
    void blankSummary_rejected() {
        EscalationRequest req = request();
        req.setSummary("  ");
        assertThat(service.createEscalation(req, "USR-000001").getMessage()).contains("summary is required");
    }

    @Test
    void noUserId_rejected() {
        EscalationRequest req = request();
        req.setUserId(null);
        // no raisedBy resolvable
        EscalationResponse r = service.createEscalation(req, null);
        assertThat(r.getMessage()).contains("userId is required");
    }

    @Test
    void passengerNotFound_rejected() {
        when(userAccountRepository.findById("USR-000001")).thenReturn(Optional.empty());
        EscalationResponse r = service.createEscalation(request(), null);
        assertThat(r.getMessage()).contains("Passenger user not found");
    }

    @Test
    void success_createsOpenEscalation() {
        when(userAccountRepository.findById("USR-000001")).thenReturn(Optional.of(passenger));
        lenient().when(sessionService.history(any())).thenReturn(List.of());
        stubSaveEchoesId();

        EscalationResponse r = service.createEscalation(request(), "USR-000001");

        assertThat(r.getEscalationId()).isEqualTo(99L);
        assertThat(r.getStatus()).isEqualTo("OPEN");
        assertThat(r.getTarget()).isEqualTo("CUSTOMER_SUPPORT_MANAGER");
    }

    @Test
    void fraudAllegation_routesToDgca() {
        EscalationRequest req = request();
        req.setIssueType("FRAUD_ALLEGATION");
        req.setTarget(null);
        when(userAccountRepository.findById("USR-000001")).thenReturn(Optional.of(passenger));
        stubSaveEchoesId();

        EscalationResponse r = service.createEscalation(req, "USR-000001");

        assertThat(r.getTarget()).isEqualTo("DGCA_GRIEVANCE_OFFICER");
    }

    @Test
    void implicitPassengerFromRaisedBy() {
        EscalationRequest req = request();
        req.setUserId(null);
        when(userAccountRepository.findById("USR-000001")).thenReturn(Optional.of(passenger));
        stubSaveEchoesId();

        EscalationResponse r = service.createEscalation(req, "USR-000001");

        assertThat(r.getEscalationId()).isEqualTo(99L);
    }

    @Test
    void buildsConversationHistory_whenSessionPresent() {
        EscalationRequest req = request();
        req.setSessionId("sess-1");
        when(userAccountRepository.findById("USR-000001")).thenReturn(Optional.of(passenger));
        when(sessionService.history("sess-1")).thenReturn(List.of(new ChatMessageDto("user", "help me")));
        stubSaveEchoesId();

        EscalationResponse r = service.createEscalation(req, "USR-000001");

        assertThat(r.getEscalationId()).isEqualTo(99L);
    }
}
