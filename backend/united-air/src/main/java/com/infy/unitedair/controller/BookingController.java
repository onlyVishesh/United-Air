package com.infy.unitedair.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.dto.BookingStatusUpdateRequest;
import com.infy.unitedair.dto.ManagedBookingDto;
import com.infy.unitedair.dto.MyBookingDto;
import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.UserAccountRepository;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/bookings")
@SecurityRequirement(name = "bearerAuth")
public class BookingController {

    private final BookingRepository bookingRepository;
    private final UserAccountRepository userAccountRepository;
    private final UserContext userContext;

    public BookingController(BookingRepository bookingRepository,
            UserAccountRepository userAccountRepository,
            UserContext userContext) {
        this.bookingRepository = bookingRepository;
        this.userAccountRepository = userAccountRepository;
        this.userContext = userContext;
    }

    @GetMapping("/my")
    public ResponseEntity<List<MyBookingDto>> myBookings() {
        String username = userContext.username();
        if (username == null || username.isBlank()) {
            return ResponseEntity.status(401).build();
        }
        UserAccount user = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        List<Booking> bookings = bookingRepository.findByUserUserId(user.getUserId());
        List<MyBookingDto> response = new ArrayList<>();
        for (Booking b : bookings) {
            response.add(new MyBookingDto(
                    b.getPnr(),
                    b.getFlightNo(),
                    b.getFlightDate(),
                    b.getSeatNo(),
                    b.getFare(),
                    b.getStatus()));
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/manage")
    public ResponseEntity<?> manageBookings() {
        if (!isStaffOrAdmin()) {
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Access denied. Booking management is restricted to AIRLINE_STAFF and ADMIN."));
        }

        List<Booking> bookings = bookingRepository.findAllByOrderByBookedAtDesc();
        List<ManagedBookingDto> response = new ArrayList<>();
        for (Booking b : bookings) {
            String userId = b.getUser() == null ? null : b.getUser().getUserId();
            String username = b.getUser() == null ? null : b.getUser().getUsername();
            response.add(new ManagedBookingDto(
                    b.getPnr(),
                    userId,
                    username,
                    b.getFlightNo(),
                    b.getFlightDate(),
                    b.getSeatNo(),
                    b.getFare(),
                    b.getStatus(),
                    b.getBookedAt(),
                    b.getUpdatedAt()));
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/manage/options")
    public ResponseEntity<?> manageOptions() {
        if (!isStaffOrAdmin()) {
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Access denied. Booking management is restricted to AIRLINE_STAFF and ADMIN."));
        }
        return ResponseEntity.ok(Map.of("allowedStatuses", List.of("CONFIRMED", "PROCESSING", "CHECKED_IN", "REFUND_REQUESTED", "REFUND_INITIATED", "REFUNDED")));
    }

    @PatchMapping("/{pnr}/status")
    public ResponseEntity<?> updateBookingStatus(@PathVariable String pnr,
            @RequestBody BookingStatusUpdateRequest request) {
        if (!isStaffOrAdmin()) {
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Access denied. Booking management is restricted to AIRLINE_STAFF and ADMIN."));
        }

        if (request == null || request.getStatus() == null || request.getStatus().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "status is required"));
        }

        String normalized = normalizeStatus(request.getStatus());
        if (normalized == null) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", "Unsupported status",
                "allowed", List.of("CONFIRMED", "PROCESSING", "CHECKED_IN", "REFUND_REQUESTED", "REFUND_INITIATED", "REFUND_PROCESSED")));
        }

        Booking booking = bookingRepository.findById(pnr).orElse(null);
        if (booking == null) {
            return ResponseEntity.status(404).body(Map.of("error", "Booking not found", "pnr", pnr));
        }

        booking.setStatus(normalized);
        Booking saved = bookingRepository.save(booking);

        String userId = saved.getUser() == null ? null : saved.getUser().getUserId();
        String username = saved.getUser() == null ? null : saved.getUser().getUsername();
        ManagedBookingDto dto = new ManagedBookingDto(
                saved.getPnr(),
                userId,
                username,
                saved.getFlightNo(),
                saved.getFlightDate(),
                saved.getSeatNo(),
                saved.getFare(),
                saved.getStatus(),
                saved.getBookedAt(),
                saved.getUpdatedAt());
        return ResponseEntity.ok(dto);
    }

    private boolean isStaffOrAdmin() {
        String role = userContext.role();
        return "AIRLINE_STAFF".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    private String normalizeStatus(String rawStatus) {
        String normalized = rawStatus.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        return switch (normalized) {
            case "CONFIRMED" -> "CONFIRMED";
            case "PROCESSING" -> "PROCESSING";
            case "CHECKED_IN", "CHECKIN", "CHECKED-IN" -> "CHECKED_IN";
            case "REFUND_REQUESTED" -> "REFUND_REQUESTED";
            case "REFUND_INITIATED" -> "REFUND_INITIATED";
            case "REFUND_PROCESSED", "REFUNDED" -> "REFUNDED";
            default -> null;
        };
    }
}
