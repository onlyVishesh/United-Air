package com.infy.unitedair.tools;

import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.FlightStatus;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.FlightRepository;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;

@Component
public class CheckInStatusTool {

    private static final DateTimeFormatter OUTPUT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ToolCallTracker toolCallTracker;
    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final AuditService auditService;
    private final AuditContext auditContext;

    public CheckInStatusTool(ToolCallTracker toolCallTracker,
                             BookingRepository bookingRepository,
                             FlightRepository flightRepository,
                             AuditService auditService,
                             AuditContext auditContext) {
        this.toolCallTracker = toolCallTracker;
        this.bookingRepository = bookingRepository;
        this.flightRepository = flightRepository;
        this.auditService = auditService;
        this.auditContext = auditContext;
    }

    /**
     * Tool name: Check-In Status Tool
     * Purpose: Queries live flight status (on-time, delayed, cancelled, gate number) and initiates online check-in for eligible Passengers
     * Invoked when: Passenger asks about check-in window, flight status, or boarding gate information
     */
    @Tool(name = "CheckInStatusTool", description = "Queries live flight status (scheduled, delayed, departed, landed, cancelled) by flight number and travel date. Inputs: flightNumber like 'UA101' and travelDate in yyyy-MM-dd format.")
    public String checkInStatus(String flightNumber, String travelDate) {
        toolCallTracker.record("Check-In Status Tool");
        String output = lookup(flightNumber, travelDate);
        auditService.record(auditContext.sessionId(), "Check-In Status Tool",
                "{\"flightNumber\":\"" + flightNumber + "\",\"travelDate\":\"" + travelDate + "\"}",
                output, auditContext.actorRole(), null);
        return output;
    }

    /**
     * Performs passenger check-in by PNR when the associated flight is in
     * CHECKIN_IN_PROGRESS state. If eligible, booking status is updated to
     * CHECKED_IN.
     */
    @Tool(name = "PassengerCheckInTool", description = "Checks in a passenger by PNR. Allowed only when the booking's flight status is CHECKIN_IN_PROGRESS. On success updates booking status to CHECKED_IN.")
    public String checkInByPnr(String pnr) {
        toolCallTracker.record("Check-In Status Tool");

        String output = doCheckInByPnr(pnr);
        auditService.record(auditContext.sessionId(), "Check-In Status Tool",
                "{\"action\":\"CHECK_IN\",\"pnr\":\"" + pnr + "\"}",
                output, auditContext.actorRole(), pnr);
        return output;
    }

    private String lookup(String flightNumber, String travelDate) {
        if (flightNumber == null || flightNumber.isBlank() || travelDate == null || travelDate.isBlank()) {
            return "Please provide the flight number and travel date (yyyy-MM-dd).";
        }
        LocalDate date;
        try {
            date = LocalDate.parse(travelDate.trim());
        } catch (DateTimeParseException ex) {
            return "Invalid travelDate format. Use yyyy-MM-dd.";
        }
        Optional<Flight> flight = flightRepository.findById(flightNumber.trim().toUpperCase(Locale.ROOT));
        if (flight.isEmpty() || !date.equals(flight.get().getFlightDate())) {
            return "No flight " + flightNumber + " found on " + travelDate + ".";
        }
        Flight f = flight.get();
        return "Flight " + f.getFlightNo()
                + " on " + f.getFlightDate()
                + " | " + f.getOrigin() + " -> " + f.getDestination()
                + " | departure: " + f.getDeparture().format(OUTPUT_FORMAT)
                + " | arrival: " + f.getArrival().format(OUTPUT_FORMAT)
                + " | status: " + f.getStatus();
    }

    private String doCheckInByPnr(String pnr) {
        if (pnr == null || pnr.isBlank()) {
            return "Please provide a valid PNR (e.g., PNR002).";
        }

        String normalizedPnr = pnr.trim().toUpperCase(Locale.ROOT);
        Optional<Booking> bookingOpt = bookingRepository.findById(normalizedPnr);
        if (bookingOpt.isEmpty()) {
            return "No booking found for PNR " + normalizedPnr + ".";
        }

        Booking booking = bookingOpt.get();
        Optional<Flight> flightOpt = flightRepository.findById(booking.getFlightNo());
        if (flightOpt.isEmpty() || !booking.getFlightDate().equals(flightOpt.get().getFlightDate())) {
            return "No flight found for booking " + normalizedPnr + ".";
        }

        Flight flight = flightOpt.get();
        if (flight.getStatus() != FlightStatus.CHECKIN_IN_PROGRESS) {
            return "Check-in is not available yet for PNR " + normalizedPnr
                    + ". Current flight status is " + flight.getStatus()
                    + ". Check-in requires CHECKIN_IN_PROGRESS.";
        }

        if ("CHECKED_IN".equalsIgnoreCase(booking.getStatus())) {
            return "PNR " + normalizedPnr + " is already CHECKED_IN.";
        }

        booking.setStatus("CHECKED_IN");
        bookingRepository.save(booking);

        return "Check-in successful for PNR " + booking.getPnr()
                + " | flight: " + booking.getFlightNo()
                + " | date: " + booking.getFlightDate()
                + " | seat: " + booking.getSeatNo()
                + " | status: " + booking.getStatus();
    }

}

