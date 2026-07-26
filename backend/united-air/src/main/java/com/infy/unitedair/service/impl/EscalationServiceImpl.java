package com.infy.unitedair.service.impl;

import com.infy.unitedair.dto.ChatMessageDto;
import com.infy.unitedair.dto.EscalationRequest;
import com.infy.unitedair.dto.EscalationResponse;
import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.Escalation;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.EscalationRepository;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.EscalationService;
import com.infy.unitedair.service.SessionService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class EscalationServiceImpl implements EscalationService {

    private final EscalationRepository escalationRepository;
    private final UserAccountRepository userAccountRepository;
    private final BookingRepository bookingRepository;
    private final SessionService sessionService;

    public EscalationServiceImpl(EscalationRepository escalationRepository,
                                 UserAccountRepository userAccountRepository,
                                 BookingRepository bookingRepository,
                                 SessionService sessionService) {
        this.escalationRepository = escalationRepository;
        this.userAccountRepository = userAccountRepository;
        this.bookingRepository = bookingRepository;
        this.sessionService = sessionService;
    }

    @Override
    public EscalationResponse createEscalation(EscalationRequest request, String raisedByUserId) {
        if (request == null) {
            return new EscalationResponse(null, "REJECTED", null, "Escalation request is required.");
        }
        if (request.getSummary() == null || request.getSummary().isBlank()) {
            return new EscalationResponse(null, "REJECTED", null, "summary is required for escalation.");
        }

        UserAccount raisedBy = null;
        if (raisedByUserId != null && !raisedByUserId.isBlank()) {
            raisedBy = userAccountRepository.findById(raisedByUserId.trim()).orElse(null);
        }

        String passengerUserId = request.getUserId();
        if ((passengerUserId == null || passengerUserId.isBlank()) && raisedBy != null) {
            // For passenger-initiated escalation, allow implicit user context.
            passengerUserId = raisedBy.getUserId();
        }

        if (passengerUserId == null || passengerUserId.isBlank()) {
            return new EscalationResponse(null, "REJECTED", null, "userId is required for escalation.");
        }

        UserAccount passenger = userAccountRepository.findById(passengerUserId.trim()).orElse(null);
        if (passenger == null) {
            return new EscalationResponse(null, "REJECTED", null, "Passenger user not found.");
        }

        Booking booking = null;
        if (request.getPnr() != null && !request.getPnr().isBlank()) {
            booking = bookingRepository.findById(request.getPnr().trim().toUpperCase(Locale.ROOT)).orElse(null);
        }

        String issueType = normalizeIssueType(request.getIssueType());
        String target = normalizeTarget(request.getTarget(), issueType);
        String history = buildConversationHistory(request.getSessionId());

        Escalation escalation = new Escalation();
        escalation.setPassenger(passenger);
        escalation.setRaisedBy(raisedBy);
        escalation.setBooking(booking);
        escalation.setIssueType(issueType);
        escalation.setSummary(request.getSummary().trim());
        escalation.setConversationHistory(history);
        escalation.setTarget(target);
        escalation.setStatus("OPEN");

        Escalation saved = escalationRepository.save(escalation);
        return new EscalationResponse(
                saved.getEscalationId(),
                saved.getStatus(),
                saved.getTarget(),
                "Escalation raised successfully for review."
        );
    }

    private String normalizeIssueType(String issueType) {
        if (issueType == null || issueType.isBlank()) {
            return "OTHER";
        }
        String normalized = issueType.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        return switch (normalized) {
            case "BOOKING_DISPUTE" -> "BOOKING_DISPUTE";
            case "REFUND_DENIAL" -> "REFUND_DENIAL";
            case "FRAUD_ALLEGATION" -> "FRAUD_ALLEGATION";
            default -> "OTHER";
        };
    }

    private String normalizeTarget(String requestedTarget, String issueType) {
        if (requestedTarget != null && !requestedTarget.isBlank()) {
            String normalized = requestedTarget.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
            if ("CUSTOMER_SUPPORT_MANAGER".equals(normalized) || "DGCA_GRIEVANCE_OFFICER".equals(normalized)) {
                return normalized;
            }
        }
        if ("FRAUD_ALLEGATION".equals(issueType)) {
            return "DGCA_GRIEVANCE_OFFICER";
        }
        return "CUSTOMER_SUPPORT_MANAGER";
    }

    private String buildConversationHistory(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return null;
        }
        List<ChatMessageDto> history = sessionService.history(sessionId);
        if (history == null || history.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (ChatMessageDto msg : history) {
            if (msg == null || msg.getContent() == null) {
                continue;
            }
            sb.append(msg.getRole() == null ? "message" : msg.getRole())
                    .append(": ")
                    .append(msg.getContent())
                    .append("\n");
        }
        return sb.toString().trim();
    }
}
