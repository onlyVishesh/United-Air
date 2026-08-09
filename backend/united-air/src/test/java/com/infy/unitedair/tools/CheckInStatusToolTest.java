package com.infy.unitedair.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.FlightStatus;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.FlightRepository;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;

@ExtendWith(MockitoExtension.class)
class CheckInStatusToolTest {

    @Mock
    private ToolCallTracker toolCallTracker;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private FlightRepository flightRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private AuditContext auditContext;

    @InjectMocks
    private CheckInStatusTool tool;

    @BeforeEach
    void setUp() {
        when(auditContext.sessionId()).thenReturn("sess-1");
        when(auditContext.actorRole()).thenReturn("PASSENGER");
    }

    private Flight flight(FlightStatus status) {
        Flight f = new Flight();
        f.setFlightNo("UA101");
        f.setFlightDate(LocalDate.of(2026, 8, 1));
        f.setOrigin("DEL");
        f.setDestination("BOM");
        f.setDeparture(LocalDateTime.of(2026, 8, 1, 10, 0));
        f.setArrival(LocalDateTime.of(2026, 8, 1, 12, 0));
        f.setStatus(status);
        return f;
    }

    private Booking booking(String status) {
        Booking b = new Booking();
        b.setPnr("PNR002");
        b.setFlightNo("UA101");
        b.setFlightDate(LocalDate.of(2026, 8, 1));
        b.setSeatNo("2B");
        b.setStatus(status);
        return b;
    }

    // ---------- checkInStatus ----------

    @Test
    void checkInStatus_blank_returnsPrompt() {
        assertThat(tool.checkInStatus("", "2026-08-01")).contains("Please provide the flight number");
    }

    @Test
    void checkInStatus_badDate_returnsError() {
        assertThat(tool.checkInStatus("UA101", "bad")).contains("Invalid travelDate");
    }

    @Test
    void checkInStatus_flightNotFound_returnsError() {
        when(flightRepository.findById("UA101")).thenReturn(Optional.empty());
        assertThat(tool.checkInStatus("ua101", "2026-08-01")).contains("No flight ua101 found");
    }

    @Test
    void checkInStatus_found_returnsDetails() {
        when(flightRepository.findById("UA101")).thenReturn(Optional.of(flight(FlightStatus.SCHEDULED)));

        String out = tool.checkInStatus("UA101", "2026-08-01");

        assertThat(out).contains("Flight UA101").contains("DEL -> BOM").contains("status: SCHEDULED");
        verify(toolCallTracker).record("Check-In Status Tool");
    }

    // ---------- checkInByPnr ----------

    @Test
    void checkInByPnr_blank_returnsPrompt() {
        assertThat(tool.checkInByPnr("  ")).contains("Please provide a valid PNR");
    }

    @Test
    void checkInByPnr_bookingNotFound_returnsError() {
        when(bookingRepository.findById("PNR002")).thenReturn(Optional.empty());
        assertThat(tool.checkInByPnr("pnr002")).contains("No booking found");
    }

    @Test
    void checkInByPnr_flightNotFound_returnsError() {
        when(bookingRepository.findById("PNR002")).thenReturn(Optional.of(booking("CONFIRMED")));
        when(flightRepository.findById(any(String.class))).thenReturn(Optional.empty());
        assertThat(tool.checkInByPnr("PNR002")).contains("No flight found for booking");
    }

    @Test
    void checkInByPnr_flightNotInProgress_returnsError() {
        when(bookingRepository.findById("PNR002")).thenReturn(Optional.of(booking("CONFIRMED")));
        when(flightRepository.findById(any(String.class))).thenReturn(Optional.of(flight(FlightStatus.SCHEDULED)));
        assertThat(tool.checkInByPnr("PNR002")).contains("Check-in is not available yet");
    }

    @Test
    void checkInByPnr_alreadyCheckedIn_returnsMessage() {
        when(bookingRepository.findById("PNR002")).thenReturn(Optional.of(booking("CHECKED_IN")));
        when(flightRepository.findById(any(String.class)))
            .thenReturn(Optional.of(flight(FlightStatus.CHECKIN_IN_PROGRESS)));
        assertThat(tool.checkInByPnr("PNR002")).contains("already CHECKED_IN");
    }

    @Test
    void checkInByPnr_success_setsCheckedIn() {
        Booking b = booking("CONFIRMED");
        when(bookingRepository.findById("PNR002")).thenReturn(Optional.of(b));
        when(flightRepository.findById(any(String.class)))
            .thenReturn(Optional.of(flight(FlightStatus.CHECKIN_IN_PROGRESS)));

        String out = tool.checkInByPnr("PNR002");

        assertThat(out).contains("Check-in successful for PNR PNR002");
        assertThat(b.getStatus()).isEqualTo("CHECKED_IN");
        verify(bookingRepository).save(b);
    }
}
