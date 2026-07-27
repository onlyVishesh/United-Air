package com.infy.unitedair.tools;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.Seat;
import com.infy.unitedair.entity.SeatClass;
import com.infy.unitedair.entity.SeatId;
import com.infy.unitedair.entity.SeatOccupancyStatus;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.FlightRepository;
import com.infy.unitedair.repository.SeatRepository;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;

@Component
public class BookingManagementTool {

    private final ToolCallTracker toolCallTracker;
    private final BookingRepository bookingRepository;
    private final AuditService auditService;
    private final AuditContext auditContext;
    private final UserContext userContext;
    private final SeatRepository seatRepository;
    private final FlightRepository flightRepository;
    private final UserAccountRepository userAccountRepository;
    private final Map<String, List<String>> specialServiceRequests = new ConcurrentHashMap<>();
    private final Map<String, BigDecimal> refundOverrideAmounts = new ConcurrentHashMap<>();

    public BookingManagementTool(ToolCallTracker toolCallTracker,
            BookingRepository bookingRepository,
            AuditService auditService,
            AuditContext auditContext,
            UserContext userContext,
            SeatRepository seatRepository,
            FlightRepository flightRepository,
            UserAccountRepository userAccountRepository) {
        this.toolCallTracker = toolCallTracker;
        this.bookingRepository = bookingRepository;
        this.auditService = auditService;
        this.auditContext = auditContext;
        this.userContext = userContext;
        this.seatRepository = seatRepository;
        this.flightRepository = flightRepository;
        this.userAccountRepository = userAccountRepository;
    }

    private SeatClass inferRequestedSeatClass(String requestedSeat) {
        if (requestedSeat == null || requestedSeat.isBlank()) {
            return SeatClass.ECO;
        }
        String normalized = requestedSeat.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("B")) {
            return SeatClass.BUSINESS;
        }
        if (normalized.startsWith("P")) {
            return SeatClass.PREM_ECO;
        }
        if (normalized.startsWith("E")) {
            return SeatClass.ECO;
        }
        if (normalized.matches("\\d+[A-F]")) {
            return SeatClass.ECO;
        }
        return SeatClass.ECO;
    }

    private boolean isStaffOrAdmin() {
        String role = auditContext.actorRole();
        return "AIRLINE_STAFF".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    private String passengerOwnershipError(String normalizedPnr) {
        String role = auditContext.actorRole();
        String ctxUserId = userContext.userId();
        if ("PASSENGER".equalsIgnoreCase(role) && ctxUserId != null && !ctxUserId.isBlank()) {
            Optional<Booking> own = bookingRepository.findByPnrAndUserUserId(normalizedPnr, ctxUserId);
            if (own.isEmpty()) {
                return "Access denied: passenger can only modify their own booking.";
            }
        }
        return null;
    }

    private Optional<Seat> findCandidateSeat(String flightNo, String preferredSeatNo, SeatClass fallbackClass) {
        if (preferredSeatNo != null && !preferredSeatNo.isBlank()) {
            SeatId preferredSeatId = new SeatId(flightNo, preferredSeatNo.trim().toUpperCase(Locale.ROOT));
            Optional<Seat> preferred = seatRepository.findById(preferredSeatId);
            if (preferred.isPresent() && preferred.get().getOccupancyStatus() == SeatOccupancyStatus.EMPTY) {
                return preferred;
            }
        }
        return seatRepository.findFirstByIdFlightNoAndSeatClassAndOccupancyStatusOrderByIdSeatNoAsc(
                flightNo,
                fallbackClass,
                SeatOccupancyStatus.EMPTY);
    }

    private String normalizeServiceCode(String serviceCode) {
        if (serviceCode == null || serviceCode.isBlank()) {
            return null;
        }
        String normalized = serviceCode.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (normalized) {
            case "WCHR", "WCHC", "WCHW", "UM", "MEDA", "PETC", "VGML", "KSML", "DBML", "BLML", "CHML" -> normalized;
            default -> null;
        };
    }

    private String serviceLeadTimeHint(String code) {
        if (code == null) {
            return "Standard service window applies.";
        }
        return switch (code) {
            case "MEDA" -> "Requires medical clearance at least 48 hours before departure.";
            case "UM" -> "Request at least 24 hours before departure with guardian details.";
            case "PETC" -> "Request at least 24 hours before departure; pet carrier and weight limits apply.";
            case "WCHR", "WCHC", "WCHW" -> "Request at least 12 hours before departure for smooth coordination.";
            case "VGML", "KSML", "DBML", "BLML", "CHML" ->
                "Meal requests should be placed at least 24 hours before departure.";
            default -> "Standard service window applies.";
        };
    }

    private BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            BigDecimal parsed = new BigDecimal(raw.trim());
            if (parsed.compareTo(BigDecimal.ZERO) < 0) {
                return null;
            }
            return parsed;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * Tool name: Booking Management Tool
     * Purpose: Retrieves PNR details, processes itinerary modifications,
     * cancellations, and initiates refund workflows against the reservations system
     * Invoked when: Passenger asks for booking details, modifications, or refund
     * status by PNR
     */
    @Tool(name = "retrievePnr", description = "Retrieves PNR (booking reference) details such as flight number, travel date, seat no, fare and booking status from the reservations system. Input: a 6-character PNR like 'PNR001'/'pnr001'.")
    public String retrievePnr(String pnr) {
        toolCallTracker.record("Booking Management Tool");
        String output = lookupWithOwnership(pnr.toUpperCase());
        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"RETRIEVE_PNR\",\"pnr\":\"" + pnr + "\"}", output,
                auditContext.actorRole(), pnr);
        return output;
    }

    @Tool(name = "MyBookingsTool", description = "Lists all booking PNRs for a given user id (for example USR-000001).")
    public String myBookings(String userId) {
        toolCallTracker.record("Booking Management Tool");
        if (userId == null || userId.isBlank()) {
            return "Please provide your user id to fetch bookings.";
        }
        String normalized = userId.trim();
        List<Booking> bookings = bookingRepository.findByUserUserId(normalized);
        if (bookings.isEmpty()) {
            return "No bookings found for user " + normalized + ".";
        }
        StringBuilder out = new StringBuilder();
        out.append("Bookings for user ").append(normalized).append(": ");
        for (int i = 0; i < bookings.size(); i++) {
            Booking b = bookings.get(i);
            if (i > 0) {
                out.append(", ");
            }
            out.append(b.getPnr())
                    .append("(")
                    .append(b.getFlightNo())
                    .append(" ")
                    .append(b.getFlightDate())
                    .append(" seat:")
                    .append(b.getSeatNo())
                    .append(" fare:")
                    .append(b.getFare())
                    .append(")");
        }
        String output = out.toString();
        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"MY_BOOKINGS\",\"userId\":\"" + userId + "\"}", output,
                auditContext.actorRole(), null);
        return output;
    }

    private String lookupWithOwnership(String pnr) {
        if (pnr == null || pnr.isBlank()) {
            return "No PNR was provided. Please share your 6-character booking reference (e.g., PNR001).";
        }

        String normalizedPnr = pnr.trim().toUpperCase(Locale.ROOT);
        String role = auditContext.actorRole();
        String userId = userContext.userId();

        if ("PASSENGER".equalsIgnoreCase(role) && userId != null && !userId.isBlank()) {
            Optional<Booking> ownBooking = bookingRepository.findByPnrAndUserUserId(normalizedPnr, userId);
            if (ownBooking.isEmpty()) {
                return "Access denied: passenger can only retrieve their own booking reference.";
            }
        }
        return lookup(normalizedPnr);
    }

    private String lookup(String pnr) {
        if (pnr == null || pnr.isBlank()) {
            return "No PNR was provided. Please share your 6-character booking reference (e.g., PNR001).";
        }
        String normalized = pnr.trim().toUpperCase(Locale.ROOT);
        Optional<Booking> booking = bookingRepository.findById(normalized);
        if (booking.isEmpty()) {
            return "No booking found for PNR " + normalized + ".";
        }
        Booking b = booking.get();
        return "Booking " + b.getPnr()
                + " | user: " + (b.getUser() != null ? b.getUser().getUserId() : "N/A")
                + " | flight: " + b.getFlightNo()
                + " | date: " + b.getFlightDate()
                + " | seat: " + b.getSeatNo()
                + " | fare: " + b.getFare()
                + " | status: " + b.getStatus();
    }

    @Tool(name = "addBooking", description = "Creates a booking. Input: flightNo (e.g. UA401), flightDate (yyyy-MM-dd), seatNo (e.g. 1A). Returns new PNR or an error message.")
    public String addBooking(String flightNo, String flightDateStr, String seatNo) {
        toolCallTracker.record("Booking Management Tool");

        if (flightNo == null || flightNo.isBlank() || flightDateStr == null || flightDateStr.isBlank() || seatNo == null
                || seatNo.isBlank()) {
            return "Please provide flight number, flight date (yyyy-MM-dd) and seat number.";
        }

        String normalizedFlight = flightNo.trim().toUpperCase(Locale.ROOT);
        String normalizedSeat = seatNo.trim().toUpperCase(Locale.ROOT);

        java.time.LocalDate flightDate;
        try {
            flightDate = java.time.LocalDate.parse(flightDateStr.trim());
        } catch (java.time.format.DateTimeParseException e) {
            return "Invalid flight date format. Please use yyyy-MM-dd.";
        }

        if (flightRepository != null) {
            var fopt = flightRepository.findById(normalizedFlight);
            if (fopt.isEmpty() || !flightDate.equals(fopt.get().getFlightDate())) {
                return "No flight found for " + normalizedFlight + " on " + flightDate + ".";
            }
        }

        SeatId seatId = new SeatId(normalizedFlight, normalizedSeat);
        java.util.Optional<Seat> seatOpt = seatRepository.findById(seatId);
        if (seatOpt.isEmpty()) {
            return "Requested seat not found for flight " + normalizedFlight + ".";
        }
        Seat seat = seatOpt.get();
        if (seat.getOccupancyStatus() == SeatOccupancyStatus.BOOKED) {
            return "Requested seat " + normalizedSeat + " is already booked.";
        }

        // Resolve user
        String userId = userContext.userId();
        UserAccount user = null;
        if (userId == null || userId.isBlank()) {
            String username = userContext.username();
            if (username == null || username.isBlank()) {
                return "User not authenticated. Please login to create a booking.";
            }
            user = userAccountRepository.findByUsername(username).orElse(null);
            if (user == null) {
                return "Authenticated user not found in system.";
            }
            userId = user.getUserId();
        } else {
            user = userAccountRepository.findById(userId).orElse(null);
            if (user == null) {
                return "User id from context not found in system.";
            }
        }

        // Determine next PNR
        int max = 0;
        java.util.List<Booking> all = bookingRepository.findAll();
        for (Booking b : all) {
            String p = b.getPnr();
            if (p != null) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("PNR(\\d+)").matcher(p);
                if (m.matches()) {
                    try {
                        int n = Integer.parseInt(m.group(1));
                        if (n > max)
                            max = n;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        int next = max + 1;
        String newPnr = String.format("PNR%03d", next);

        // Create booking
        Booking booking = new Booking();
        booking.setPnr(newPnr);
        booking.setFlightNo(normalizedFlight);
        booking.setFlightDate(flightDate);
        booking.setSeatNo(normalizedSeat);
        booking.setFare(seat.getFare());
        booking.setStatus("CONFIRMED");
        booking.setBookedAt(java.time.LocalDateTime.now());
        booking.setUser(user);

        bookingRepository.save(booking);

        // mark seat as booked
        seat.setOccupancyStatus(SeatOccupancyStatus.BOOKED);
        seatRepository.save(seat);

        String output = newPnr;
        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"ADD_BOOKING\",\"pnr\":\"" + newPnr + "\"}", output,
                auditContext.actorRole(), userId);

        return output;
    }

}
