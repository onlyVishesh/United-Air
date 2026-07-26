package com.infy.unitedair.controller;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.ConversationMetricDto;
import com.infy.unitedair.dto.UserSummaryDto;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.AuditService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {

    private final UserAccountRepository userAccountRepository;
    private final UserContext userContext;
    
    @Autowired(required = false)
    private AuditService auditService;

    public AdminController(UserAccountRepository userAccountRepository, UserContext userContext) {
        this.userAccountRepository = userAccountRepository;
        this.userContext = userContext;
    }

    @GetMapping("/users")
    public ResponseEntity<?> listUsers() {
        if (!"ADMIN".equalsIgnoreCase(userContext.role())) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied. Admin role required."));
        }

        List<UserSummaryDto> users = userAccountRepository.findAll()
                .stream()
                .map(u -> new UserSummaryDto(u.getUserId(), u.getUsername(), u.getRole().name()))
                .toList();

        return ResponseEntity.ok(users);
    }

    @GetMapping("/metrics/conversations")
    public ResponseEntity<?> conversationMetrics() {
        if (!"ADMIN".equalsIgnoreCase(userContext.role())) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied. Admin role required."));
        }

        // Return empty list if audit service is not available
        if (auditService == null) {
            LocalDate now = LocalDate.now();
            List<ConversationMetricDto> emptyMetrics = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                LocalDate date = now.minusDays(6 - i);
                emptyMetrics.add(new ConversationMetricDto(date.format(DateTimeFormatter.ofPattern("EEE")), 0));
            }
            return ResponseEntity.ok(emptyMetrics);
        }

        // Query all audit entries
        List<com.infy.unitedair.model.AuditLogEntry> entries = auditService.query(null, null, null, null);

        // Group by day over the last 7 days
        LocalDate now = LocalDate.now();
        Map<String, Integer> dayCount = new ConcurrentHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = now.minusDays(i);
            dayCount.put(date.format(DateTimeFormatter.ofPattern("EEE")), 0);
        }

        ZoneId zoneId = ZoneId.systemDefault();
        for (com.infy.unitedair.model.AuditLogEntry entry : entries) {
            try {
                Instant instant = Instant.parse(entry.getTimestamp());
                LocalDate entryDate = instant.atZone(zoneId).toLocalDate();

                // Only count entries from the last 7 days
                if (!entryDate.isBefore(now.minusDays(7))) {
                    String dayKey = entryDate.format(DateTimeFormatter.ofPattern("EEE"));
                    dayCount.put(dayKey, dayCount.getOrDefault(dayKey, 0) + 1);
                }
            } catch (Exception e) {
                // Skip entries with invalid timestamps
            }
        }

        // Convert to DTO list maintaining order
        LocalDate date = now.minusDays(6);
        List<ConversationMetricDto> metrics = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            String day = date.format(DateTimeFormatter.ofPattern("EEE"));
            metrics.add(new ConversationMetricDto(day, dayCount.getOrDefault(day, 0)));
            date = date.plusDays(1);
        }

        return ResponseEntity.ok(metrics);
    }
}