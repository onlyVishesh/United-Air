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

    @Tool(name = "cancelBooking", description = "Requests a refund for a booking PNR. Does not delete the booking; sets status to REFUND_REQUESTED")
    public String cancelBooking(String pnr) {
        toolCallTracker.record("Booking Management Tool");

        if (pnr == null || pnr.isBlank()) {
            return "Please provide the PNR to cancel (e.g., PNR001).";
        }
        String normalized = pnr.trim().toUpperCase(Locale.ROOT);

        String role = auditContext.actorRole();
        String ctxUserId = userContext.userId();
        if ("PASSENGER".equalsIgnoreCase(role) && ctxUserId != null && !ctxUserId.isBlank()) {
            Optional<Booking> own = bookingRepository.findByPnrAndUserUserId(normalized, ctxUserId);
            if (own.isEmpty()) {
                return "Access denied: passenger can only cancel their own booking.";
            }
        }

        Optional<Booking> opt = bookingRepository.findById(normalized);
        if (opt.isEmpty()) {
            return "No booking found for PNR " + normalized + ".";
        }
        Booking booking = opt.get();
        String current = booking.getStatus();
        if (current != null && (current.equalsIgnoreCase("REFUND_INITIATED")
                || current.equalsIgnoreCase("REFUND_REQUESTED"))) {
            return "Refund already requested for PNR " + normalized + ".";
        }
        if (current != null && (current.equalsIgnoreCase("REFUND_PROCESSED")
                || current.equalsIgnoreCase("REFUNDED"))) {
            return "Booking " + normalized + " has already been refunded.";
        }

        booking.setStatus("REFUND_REQUESTED");
        booking.setUpdatedAt(java.time.LocalDateTime.now());
        bookingRepository.save(booking);

        String userIdForAudit = (booking.getUser() != null) ? booking.getUser().getUserId() : ctxUserId;
        String output = "Refund requested for PNR " + normalized;
        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"CANCEL_BOOKING\",\"pnr\":\"" + normalized + "\"}", output,
                auditContext.actorRole(), userIdForAudit);

        return output;
    }

    @Tool(name = "rescheduleFlight", description = "Reschedules an existing booking PNR to a new flight/date and seat. Inputs: pnr, newFlightNo, newFlightDate(yyyy-MM-dd), preferredSeatNo(optional).")
    public String rescheduleFlight(String pnr, String newFlightNo, String newFlightDate, String preferredSeatNo) {
        toolCallTracker.record("Booking Management Tool");

        if (pnr == null || pnr.isBlank() || newFlightNo == null || newFlightNo.isBlank() || newFlightDate == null
                || newFlightDate.isBlank()) {
            return "Please provide pnr, newFlightNo and newFlightDate (yyyy-MM-dd).";
        }

        String normalizedPnr = pnr.trim().toUpperCase(Locale.ROOT);
        String normalizedFlight = newFlightNo.trim().toUpperCase(Locale.ROOT);
        LocalDate parsedDate;
        try {
            parsedDate = LocalDate.parse(newFlightDate.trim());
        } catch (DateTimeParseException ex) {
            return "Invalid newFlightDate format. Please use yyyy-MM-dd.";
        }

        String ownershipError = passengerOwnershipError(normalizedPnr);
        if (ownershipError != null) {
            return ownershipError;
        }

        Booking booking = bookingRepository.findById(normalizedPnr).orElse(null);
        if (booking == null) {
            return "No booking found for PNR " + normalizedPnr + ".";
        }

        var flightOpt = flightRepository.findById(normalizedFlight);
        if (flightOpt.isEmpty() || !parsedDate.equals(flightOpt.get().getFlightDate())) {
            return "No flight found for " + normalizedFlight + " on " + parsedDate + ".";
        }

        boolean sameFlightDate = normalizedFlight.equalsIgnoreCase(booking.getFlightNo())
                && parsedDate.equals(booking.getFlightDate());
        if (sameFlightDate && (preferredSeatNo == null || preferredSeatNo.isBlank())) {
            return "Booking " + normalizedPnr + " is already on " + normalizedFlight + " for " + parsedDate
                    + ". Please provide a preferred seat if you want a seat change.";
        }

        String preferred = preferredSeatNo == null ? "" : preferredSeatNo.trim().toUpperCase(Locale.ROOT);
        if (sameFlightDate && !preferred.isBlank() && preferred.equalsIgnoreCase(booking.getSeatNo())) {
            return "PNR " + normalizedPnr + " already has seat " + preferred + " on that flight.";
        }

        SeatClass classHint = inferRequestedSeatClass(preferred.isBlank() ? booking.getSeatNo() : preferred);
        Optional<Seat> candidateSeat = findCandidateSeat(normalizedFlight, preferred, classHint);
        if (candidateSeat.isEmpty()) {
            return "No available " + classHint + " seats found for flight " + normalizedFlight + " on " + parsedDate
                    + ".";
        }

        Seat targetSeat = candidateSeat.get();
        String assignedSeat = targetSeat.getId().getSeatNo();

        String oldFlightNo = booking.getFlightNo();
        LocalDate oldFlightDate = booking.getFlightDate();
        String oldSeatNo = booking.getSeatNo();

        targetSeat.setOccupancyStatus(SeatOccupancyStatus.BOOKED);
        seatRepository.save(targetSeat);

        if (!(oldFlightNo.equalsIgnoreCase(normalizedFlight) && oldSeatNo.equalsIgnoreCase(assignedSeat))) {
            SeatId oldSeatId = new SeatId(oldFlightNo, oldSeatNo);
            Optional<Seat> oldSeatOpt = seatRepository.findById(oldSeatId);
            if (oldSeatOpt.isPresent()) {
                Seat oldSeat = oldSeatOpt.get();
                oldSeat.setOccupancyStatus(SeatOccupancyStatus.EMPTY);
                seatRepository.save(oldSeat);
            }
        }

        booking.setFlightNo(normalizedFlight);
        booking.setFlightDate(parsedDate);
        booking.setSeatNo(assignedSeat);
        booking.setFare(targetSeat.getFare());
        booking.setStatus("CONFIRMED");
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);

        boolean fallbackAssigned = !preferred.isBlank() && !preferred.equalsIgnoreCase(assignedSeat);
        String output = fallbackAssigned
                ? "Rescheduled PNR " + normalizedPnr + " to " + normalizedFlight + " on " + parsedDate
                        + " with seat " + assignedSeat + " (preferred " + preferred + " was unavailable)."
                : "Rescheduled PNR " + normalizedPnr + " to " + normalizedFlight + " on " + parsedDate
                        + " with seat " + assignedSeat + ".";

        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"RESCHEDULE_FLIGHT\",\"pnr\":\"" + normalizedPnr + "\",\"oldFlightNo\":\""
                        + oldFlightNo + "\",\"oldFlightDate\":\"" + oldFlightDate + "\",\"newFlightNo\":\""
                        + normalizedFlight + "\",\"newFlightDate\":\"" + parsedDate + "\"}",
                output,
                auditContext.actorRole(),
                normalizedPnr);

        return output;
    }

    @Tool(name = "updateSeat", description = "Updates seat for an existing booking PNR. Inputs: pnr, newSeatNo.")
    public String updateSeat(String pnr, String newSeatNo) {
        toolCallTracker.record("Booking Management Tool");

        if (pnr == null || pnr.isBlank() || newSeatNo == null || newSeatNo.isBlank()) {
            return "Please provide pnr and newSeatNo.";
        }

        String normalizedPnr = pnr.trim().toUpperCase(Locale.ROOT);
        String normalizedSeat = newSeatNo.trim().toUpperCase(Locale.ROOT);

        String ownershipError = passengerOwnershipError(normalizedPnr);
        if (ownershipError != null) {
            return ownershipError;
        }

        Booking booking = bookingRepository.findById(normalizedPnr).orElse(null);
        if (booking == null) {
            return "No booking found for PNR " + normalizedPnr + ".";
        }

        if (normalizedSeat.equalsIgnoreCase(booking.getSeatNo())) {
            return "PNR " + normalizedPnr + " already has seat " + normalizedSeat + ".";
        }

        // Get current seat class to determine upgrade/change strategy
        SeatId currentSeatId = new SeatId(booking.getFlightNo(), booking.getSeatNo());
        Optional<Seat> currentSeatOpt = seatRepository.findById(currentSeatId);
        SeatClass currentSeatClass = currentSeatOpt.isPresent() ? currentSeatOpt.get().getSeatClass() : SeatClass.ECO;

        // Determine target seat class: if requesting premium/business, upgrade;
        // otherwise infer from seat number
        SeatClass targetClass = SeatClass.ECO;
        boolean isKeywordRequest = false;

        if (normalizedSeat.toLowerCase().contains("premium") || normalizedSeat.toLowerCase().contains("prem")) {
            // User wants premium: upgrade to PREM_ECO if not already business
            targetClass = currentSeatClass == SeatClass.BUSINESS ? SeatClass.BUSINESS : SeatClass.PREM_ECO;
            isKeywordRequest = true;
        } else if (normalizedSeat.toLowerCase().contains("business")) {
            targetClass = SeatClass.BUSINESS;
            isKeywordRequest = true;
        } else if (normalizedSeat.toLowerCase().contains("eco")) {
            targetClass = SeatClass.ECO;
            isKeywordRequest = true;
        } else {
            // Infer from specific seat number, but don't downgrade
            SeatClass inferredClass = inferRequestedSeatClass(normalizedSeat);
            targetClass = getSeatClassHierarchy(inferredClass, currentSeatClass);
        }

        // If keyword request (premium/business/eco), only search by class, not by seat
        // name
        Optional<Seat> candidateSeat;
        if (isKeywordRequest) {
            candidateSeat = seatRepository.findFirstByIdFlightNoAndSeatClassAndOccupancyStatusOrderByIdSeatNoAsc(
                    booking.getFlightNo(),
                    targetClass,
                    SeatOccupancyStatus.EMPTY);
        } else {
            // For specific seat numbers, try exact match first, then fallback to class
            candidateSeat = findCandidateSeat(booking.getFlightNo(), normalizedSeat, targetClass);
        }
        if (candidateSeat.isEmpty()) {
            return "No available " + targetClass + " seats found on flight " + booking.getFlightNo() + ".";
        }

        Seat targetSeat = candidateSeat.get();
        String assignedSeat = targetSeat.getId().getSeatNo();

        SeatId oldSeatId = new SeatId(booking.getFlightNo(), booking.getSeatNo());
        Optional<Seat> oldSeatOpt = seatRepository.findById(oldSeatId);
        if (oldSeatOpt.isPresent()) {
            Seat oldSeat = oldSeatOpt.get();
            oldSeat.setOccupancyStatus(SeatOccupancyStatus.EMPTY);
            seatRepository.save(oldSeat);
        }

        targetSeat.setOccupancyStatus(SeatOccupancyStatus.BOOKED);
        seatRepository.save(targetSeat);

        String oldSeatNo = booking.getSeatNo();
        booking.setSeatNo(assignedSeat);
        booking.setFare(targetSeat.getFare());
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);

        boolean fallbackAssigned = !normalizedSeat.equalsIgnoreCase(assignedSeat) && !isKeywordRequest;
        String output = fallbackAssigned
                ? "Seat updated for PNR " + normalizedPnr + ": " + oldSeatNo + " -> " + assignedSeat
                        + " (requested " + normalizedSeat + " was unavailable)."
                : "Seat updated for PNR " + normalizedPnr + ": " + oldSeatNo + " -> " + assignedSeat + ".";

        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"UPDATE_SEAT\",\"pnr\":\"" + normalizedPnr + "\",\"newSeatNo\":\""
                        + normalizedSeat + "\"}",
                output,
                auditContext.actorRole(),
                normalizedPnr);

        return output;
    }

    private SeatClass getSeatClassHierarchy(SeatClass inferredClass, SeatClass currentClass) {
        // Prevent downgrade: if user has BUSINESS/PREM_ECO and requests something
        // lower, keep current
        if (currentClass == SeatClass.BUSINESS) {
            return SeatClass.BUSINESS;
        }
        if (currentClass == SeatClass.PREM_ECO && inferredClass == SeatClass.ECO) {
            return SeatClass.PREM_ECO;
        }
        return inferredClass;
    }

    @Tool(name = "addSpecialService", description = "Adds a special service request to a booking. Inputs: pnr, serviceCode (WCHR/WCHC/WCHW/UM/MEDA/PETC/VGML/KSML/DBML/BLML/CHML), notes(optional).")
    public String addSpecialService(String pnr, String serviceCode, String notes) {
        toolCallTracker.record("Booking Management Tool");

        if (pnr == null || pnr.isBlank() || serviceCode == null || serviceCode.isBlank()) {
            return "Please provide pnr and serviceCode.";
        }

        String normalizedPnr = pnr.trim().toUpperCase(Locale.ROOT);
        String ownershipError = passengerOwnershipError(normalizedPnr);
        if (ownershipError != null) {
            return ownershipError;
        }

        Booking booking = bookingRepository.findById(normalizedPnr).orElse(null);
        if (booking == null) {
            return "No booking found for PNR " + normalizedPnr + ".";
        }

        String normalizedCode = normalizeServiceCode(serviceCode);
        if (normalizedCode == null) {
            return "Unsupported service code. Allowed: WCHR, WCHC, WCHW, UM, MEDA, PETC, VGML, KSML, DBML, BLML, CHML.";
        }

        String trimmedNotes = notes == null ? "" : notes.trim();
        String entry = trimmedNotes.isBlank() ? normalizedCode : normalizedCode + " (" + trimmedNotes + ")";
        List<String> requests = specialServiceRequests.computeIfAbsent(normalizedPnr, key -> new ArrayList<>());
        synchronized (requests) {
            if (!requests.contains(entry)) {
                requests.add(entry);
            }
        }

        String output = "Special service " + normalizedCode + " recorded for PNR " + normalizedPnr
                + ". " + serviceLeadTimeHint(normalizedCode)
                + " Current services: " + String.join(", ", requests);

        String safeNotes = trimmedNotes.replace("\"", "'");
        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"ADD_SPECIAL_SERVICE\",\"pnr\":\"" + normalizedPnr + "\",\"serviceCode\":\""
                        + normalizedCode + "\",\"notes\":\"" + safeNotes + "\"}",
                output,
                auditContext.actorRole(),
                normalizedPnr);

        return output;
    }

    @Tool(name = "overrideRefund", description = "Staff/Admin only. Overrides refund processing for a booking. Inputs: pnr, approvedAmount, reason(optional).")
    public String overrideRefund(String pnr, String approvedAmount, String reason) {
        toolCallTracker.record("Booking Management Tool");

        if (!isStaffOrAdmin()) {
            return "Access denied: only AIRLINE_STAFF or ADMIN can perform refund overrides.";
        }
        if (pnr == null || pnr.isBlank()) {
            return "Please provide pnr for refund override.";
        }

        BigDecimal amount = parseAmount(approvedAmount);
        if (amount == null) {
            return "Please provide a valid non-negative approvedAmount.";
        }

        String normalizedPnr = pnr.trim().toUpperCase(Locale.ROOT);
        Booking booking = bookingRepository.findById(normalizedPnr).orElse(null);
        if (booking == null) {
            return "No booking found for PNR " + normalizedPnr + ".";
        }

        booking.setStatus("REFUND_INITIATED");
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);

        refundOverrideAmounts.put(normalizedPnr, amount);
        String reasonText = (reason == null || reason.isBlank()) ? "Manual override by staff." : reason.trim();

        String output = "Refund override recorded for PNR " + normalizedPnr
                + " | approved amount: " + amount
                + " | reason: " + reasonText;

        String safeReason = reasonText.replace("\"", "'");
        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"OVERRIDE_REFUND\",\"pnr\":\"" + normalizedPnr + "\",\"approvedAmount\":\""
                        + amount + "\",\"reason\":\"" + safeReason + "\"}",
                output,
                auditContext.actorRole(),
                normalizedPnr);

        return output;
    }

    @Tool(name = "manageOverbooking", description = "Staff/Admin only. Evaluates overbooking for a flight and suggests offload candidates. Inputs: flightNo, flightDate(yyyy-MM-dd), requiredSeats(optional, default 1).")
    public String manageOverbooking(String flightNo, String flightDate, Integer requiredSeats) {
        toolCallTracker.record("Booking Management Tool");

        if (!isStaffOrAdmin()) {
            return "Access denied: only AIRLINE_STAFF or ADMIN can manage overbooking.";
        }
        if (flightNo == null || flightNo.isBlank() || flightDate == null || flightDate.isBlank()) {
            return "Please provide flightNo and flightDate (yyyy-MM-dd).";
        }

        String normalizedFlight = flightNo.trim().toUpperCase(Locale.ROOT);
        LocalDate parsedDate;
        try {
            parsedDate = LocalDate.parse(flightDate.trim());
        } catch (DateTimeParseException ex) {
            return "Invalid flightDate format. Please use yyyy-MM-dd.";
        }

        var fopt = flightRepository.findById(normalizedFlight);
        if (fopt.isEmpty() || !parsedDate.equals(fopt.get().getFlightDate())) {
            return "No flight found for " + normalizedFlight + " on " + parsedDate + ".";
        }

        int seatsNeeded = (requiredSeats == null || requiredSeats < 1) ? 1 : requiredSeats;
        List<Seat> seats = seatRepository.findByIdFlightNo(normalizedFlight);
        int available = 0;
        int booked = 0;
        for (Seat seat : seats) {
            if (seat.getOccupancyStatus() == SeatOccupancyStatus.EMPTY) {
                available++;
            } else {
                booked++;
            }
        }

        int shortage = seatsNeeded - available;
        if (shortage <= 0) {
            String output = "No overbooking action required for " + normalizedFlight + " on " + parsedDate
                    + ". Available seats: " + available + ", requested seats: " + seatsNeeded + ".";
            auditService.record(auditContext.sessionId(), "Booking Management Tool",
                    "{\"action\":\"MANAGE_OVERBOOKING\",\"flightNo\":\"" + normalizedFlight
                            + "\",\"flightDate\":\"" + parsedDate + "\",\"requiredSeats\":" + seatsNeeded + "}",
                    output,
                    auditContext.actorRole(),
                    null);
            return output;
        }

        List<String> candidatePnrs = new ArrayList<>();
        List<Booking> bookings = bookingRepository.findAllByOrderByBookedAtDesc();
        for (Booking booking : bookings) {
            if (!normalizedFlight.equalsIgnoreCase(booking.getFlightNo())) {
                continue;
            }
            if (!parsedDate.equals(booking.getFlightDate())) {
                continue;
            }
            String status = booking.getStatus() == null ? "" : booking.getStatus().toUpperCase(Locale.ROOT);
            if (!("CONFIRMED".equals(status) || "CHECKED_IN".equals(status))) {
                continue;
            }
            candidatePnrs.add(booking.getPnr());
            if (candidatePnrs.size() >= shortage) {
                break;
            }
        }

        String candidates = candidatePnrs.isEmpty() ? "none identified" : String.join(", ", candidatePnrs);
        String output = "Overbooking alert for " + normalizedFlight + " on " + parsedDate
                + ": required seats=" + seatsNeeded
                + ", available=" + available
                + ", booked=" + booked
                + ", shortage=" + shortage
                + ". Suggested offload/compensation review PNRs: " + candidates + ".";

        auditService.record(auditContext.sessionId(), "Booking Management Tool",
                "{\"action\":\"MANAGE_OVERBOOKING\",\"flightNo\":\"" + normalizedFlight
                        + "\",\"flightDate\":\"" + parsedDate + "\",\"requiredSeats\":" + seatsNeeded + "}",
                output,
                auditContext.actorRole(),
                null);

        return output;
    }

}
