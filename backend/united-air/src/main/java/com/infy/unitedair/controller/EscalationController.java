package com.infy.unitedair.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.EscalationViewDto;
import com.infy.unitedair.entity.Escalation;
import com.infy.unitedair.repository.EscalationRepository;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/escalations")
@SecurityRequirement(name = "bearerAuth")
public class EscalationController {

    private final EscalationRepository escalationRepository;
    private final UserContext userContext;

    public EscalationController(EscalationRepository escalationRepository,
            UserContext userContext) {
        this.escalationRepository = escalationRepository;
        this.userContext = userContext;
    }

    @GetMapping
    public ResponseEntity<?> listEscalations(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "issueType", required = false) String issueType,
            @RequestParam(value = "passengerUserId", required = false) String passengerUserId,
            @RequestParam(value = "pnr", required = false) String pnr) {
        String role = userContext.role();
        if (role == null || (!("AIRLINE_STAFF".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role)))) {
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Access denied. Escalation endpoint is restricted to AIRLINE_STAFF and ADMIN only."));
        }

        String statusFilter = null;
        if (status != null && !status.isBlank()) {
            statusFilter = mapApiStatusToDbStatus(status);
            if (statusFilter == null) {
                return ResponseEntity.badRequest().body(
                        Map.of(
                                "error", "Invalid status",
                                "message",
                                "Unsupported status '" + status
                                        + "'. Allowed: OPEN, IN_PROGRESS, RESOLVED, CLOSED."));
            }
        }

        List<Escalation> all = escalationRepository.findAll();
        List<EscalationViewDto> out = new ArrayList<>();
        for (Escalation e : all) {
            if (statusFilter != null && !statusFilter.equalsIgnoreCase(e.getStatus())) {
                continue;
            }
            if (issueType != null && !issueType.isBlank() && !issueType.equalsIgnoreCase(e.getIssueType())) {
                continue;
            }
            if (passengerUserId != null && !passengerUserId.isBlank()) {
                String pid = e.getPassenger() == null ? null : e.getPassenger().getUserId();
                if (pid == null || !pid.equalsIgnoreCase(passengerUserId.trim())) {
                    continue;
                }
            }
            if (pnr != null && !pnr.isBlank()) {
                String bookingPnr = e.getBooking() == null ? null : e.getBooking().getPnr();
                if (bookingPnr == null || !bookingPnr.equalsIgnoreCase(pnr.trim().toUpperCase(Locale.ROOT))) {
                    continue;
                }
            }
            out.add(toViewDto(e));
        }
        return ResponseEntity.ok(out);
    }

    @PatchMapping("/{escalationId}/status")
    public ResponseEntity<?> updateEscalationStatus(@PathVariable Long escalationId,
            @RequestBody Map<String, String> body) {
        String role = userContext.role();
        if (role == null || (!("AIRLINE_STAFF".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role)))) {
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Access denied. Escalation endpoint is restricted to AIRLINE_STAFF and ADMIN only."));
        }

        String nextStatus = body == null ? null : body.get("status");
        if (nextStatus == null || nextStatus.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Missing status", "message", "Request body must include a non-empty 'status'."));
        }

        String dbStatus = mapApiStatusToDbStatus(nextStatus);
        if (dbStatus == null) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "error", "Invalid status",
                            "message",
                            "Unsupported status '" + nextStatus
                                    + "'. Allowed: OPEN, IN_PROGRESS, RESOLVED, CLOSED."));
        }

        Optional<Escalation> found = escalationRepository.findById(escalationId);
        if (found.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "Not found", "message", "Escalation not found: " + escalationId));
        }

        Escalation escalation = found.get();
        escalation.setStatus(dbStatus);
        Escalation saved = escalationRepository.save(escalation);
        return ResponseEntity.ok(toViewDto(saved));
    }

    private String mapApiStatusToDbStatus(String status) {
        if (status == null) {
            return null;
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "OPEN" -> "OPEN";
            case "IN_PROGRESS", "INREVIEW", "IN_REVIEW" -> "IN_REVIEW";
            case "RESOLVED" -> "RESOLVED";
            case "CLOSED", "REJECTED" -> "REJECTED";
            default -> null;
        };
    }

    private String mapDbStatusToApiStatus(String status) {
        if (status == null) {
            return null;
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "IN_REVIEW" -> "IN_PROGRESS";
            case "REJECTED" -> "CLOSED";
            default -> status.trim().toUpperCase(Locale.ROOT);
        };
    }

    private EscalationViewDto toViewDto(Escalation e) {
        EscalationViewDto dto = new EscalationViewDto();
        dto.setEscalationId(e.getEscalationId());
        dto.setPassengerUserId(e.getPassenger() == null ? null : e.getPassenger().getUserId());
        dto.setRaisedByUserId(e.getRaisedBy() == null ? null : e.getRaisedBy().getUserId());
        dto.setPnr(e.getBooking() == null ? null : e.getBooking().getPnr());
        dto.setIssueType(e.getIssueType());
        dto.setSummary(e.getSummary());
        dto.setConversationHistory(e.getConversationHistory());
        dto.setTarget(e.getTarget());
        dto.setStatus(mapDbStatusToApiStatus(e.getStatus()));
        dto.setCreatedAt(e.getCreatedAt());
        dto.setUpdatedAt(e.getUpdatedAt());
        return dto;
    }
}
