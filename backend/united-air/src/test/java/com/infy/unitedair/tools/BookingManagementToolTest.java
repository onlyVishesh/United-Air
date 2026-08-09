package com.infy.unitedair.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.Seat;
import com.infy.unitedair.entity.SeatId;
import com.infy.unitedair.entity.SeatOccupancyStatus;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.SeatRepository;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingManagementToolTest {

    @Mock
    private ToolCallTracker toolCallTracker;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private AuditContext auditContext;
    @Mock
    private UserContext userContext;
    @Mock
    private SeatRepository seatRepository;
    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private BookingManagementTool tool;

    private UserAccount user;

    @BeforeEach
    void setUp() {
        user = new UserAccount();
        user.setUserId("USR-000001");
        user.setUsername("alice");
        when(auditContext.sessionId()).thenReturn("sess-1");
        when(auditContext.actorRole()).thenReturn("PASSENGER");
    }

    private Booking booking(String pnr, String status) {
        Booking b = new Booking();
        b.setPnr(pnr);
        b.setFlightNo("UA401");
        b.setFlightDate(LocalDate.of(2026, 8, 1));
        b.setSeatNo("1A");
        b.setFare(new BigDecimal("100.00"));
        b.setStatus(status);
        b.setUser(user);
        return b;
    }

    // ---------- retrievePnr ----------

    @Test
    void retrievePnr_ownedByPassenger_returnsDetails() {
        when(userContext.userId()).thenReturn("USR-000001");
        when(bookingRepository.findByPnrAndUserUserId("PNR001", "USR-000001"))
                .thenReturn(Optional.of(booking("PNR001", "CONFIRMED")));
        when(bookingRepository.findById("PNR001")).thenReturn(Optional.of(booking("PNR001", "CONFIRMED")));

        String out = tool.retrievePnr("pnr001");

        assertThat(out).contains("Booking PNR001").contains("status: CONFIRMED");
        verify(toolCallTracker).record("Booking Management Tool");
        verify(auditService).record(anyString(), anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void retrievePnr_notOwnedByPassenger_accessDenied() {
        when(userContext.userId()).thenReturn("USR-000009");
        when(bookingRepository.findByPnrAndUserUserId("PNR001", "USR-000009"))
                .thenReturn(Optional.empty());

        String out = tool.retrievePnr("PNR001");

        assertThat(out).contains("Access denied");
    }

    @Test
    void retrievePnr_notFound_returnsNotFound() {
        when(auditContext.actorRole()).thenReturn("STAFF");
        when(userContext.userId()).thenReturn(null);
        when(bookingRepository.findById("PNR999")).thenReturn(Optional.empty());

        String out = tool.retrievePnr("PNR999");

        assertThat(out).contains("No booking found for PNR PNR999");
    }

    // ---------- myBookings ----------

    @Test
    void myBookings_blankUserId_asksForId() {
        assertThat(tool.myBookings("  ")).contains("Please provide your user id");
    }

    @Test
    void myBookings_noBookings_returnsNone() {
        when(bookingRepository.findByUserUserId("USR-000001")).thenReturn(List.of());
        assertThat(tool.myBookings("USR-000001")).contains("No bookings found");
    }

    @Test
    void myBookings_withBookings_listsThem() {
        when(bookingRepository.findByUserUserId("USR-000001"))
                .thenReturn(List.of(booking("PNR001", "CONFIRMED"), booking("PNR002", "CONFIRMED")));

        String out = tool.myBookings("USR-000001");

        assertThat(out).contains("PNR001").contains("PNR002").contains("UA401");
    }

    // ---------- addBooking ----------

    @Test
    void addBooking_missingInput_returnsPrompt() {
        assertThat(tool.addBooking("", "2026-08-01", "1A")).contains("Please provide flight number");
    }

    @Test
    void addBooking_badDate_returnsError() {
        assertThat(tool.addBooking("UA401", "notadate", "1A")).contains("Invalid flight date");
    }

    @Test
    void addBooking_seatNotFound_returnsError() {
        when(seatRepository.findById(new SeatId("UA401", "1A"))).thenReturn(Optional.empty());
        assertThat(tool.addBooking("UA401", "2026-08-01", "1A")).contains("Requested seat not found");
    }

    @Test
    void addBooking_seatAlreadyBooked_returnsError() {
        Seat seat = new Seat();
        seat.setOccupancyStatus(SeatOccupancyStatus.BOOKED);
        when(seatRepository.findById(new SeatId("UA401", "1A"))).thenReturn(Optional.of(seat));
        assertThat(tool.addBooking("UA401", "2026-08-01", "1A")).contains("already booked");
    }

    @Test
    void addBooking_notAuthenticated_returnsError() {
        Seat seat = new Seat();
        seat.setOccupancyStatus(SeatOccupancyStatus.EMPTY);
        when(seatRepository.findById(new SeatId("UA401", "1A"))).thenReturn(Optional.of(seat));
        when(userContext.userId()).thenReturn(null);
        when(userContext.username()).thenReturn(null);

        assertThat(tool.addBooking("UA401", "2026-08-01", "1A")).contains("User not authenticated");
    }

    @Test
    void addBooking_success_createsPnr() {
        Seat seat = new Seat();
        seat.setOccupancyStatus(SeatOccupancyStatus.EMPTY);
        seat.setFare(new BigDecimal("150.00"));
        when(seatRepository.findById(new SeatId("UA401", "1A"))).thenReturn(Optional.of(seat));
        when(userContext.userId()).thenReturn("USR-000001");
        when(userAccountRepository.findById("USR-000001")).thenReturn(Optional.of(user));
        when(bookingRepository.findAll()).thenReturn(List.of(booking("PNR005", "CONFIRMED")));

        String out = tool.addBooking("ua401", "2026-08-01", "1a");

        assertThat(out).isEqualTo("PNR006");
        verify(bookingRepository).save(any(Booking.class));
        verify(seatRepository).save(seat);
        assertThat(seat.getOccupancyStatus()).isEqualTo(SeatOccupancyStatus.BOOKED);
    }

    @Test
    void addBooking_usernameResolution_success() {
        Seat seat = new Seat();
        seat.setOccupancyStatus(SeatOccupancyStatus.EMPTY);
        seat.setFare(new BigDecimal("150.00"));
        when(seatRepository.findById(new SeatId("UA401", "1A"))).thenReturn(Optional.of(seat));
        when(userContext.userId()).thenReturn(null);
        when(userContext.username()).thenReturn("alice");
        when(userAccountRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(bookingRepository.findAll()).thenReturn(List.of());

        String out = tool.addBooking("UA401", "2026-08-01", "1A");

        assertThat(out).isEqualTo("PNR001");
    }

    @Test
    void addBooking_contextUserNotFound_returnsError() {
        Seat seat = new Seat();
        seat.setOccupancyStatus(SeatOccupancyStatus.EMPTY);
        when(seatRepository.findById(new SeatId("UA401", "1A"))).thenReturn(Optional.of(seat));
        when(userContext.userId()).thenReturn("USR-XXX");
        when(userAccountRepository.findById("USR-XXX")).thenReturn(Optional.empty());

        assertThat(tool.addBooking("UA401", "2026-08-01", "1A")).contains("User id from context not found");
    }

    // ---------- cancelBooking ----------

    @Test
    void cancelBooking_blank_returnsPrompt() {
        assertThat(tool.cancelBooking("  ")).contains("Please provide the PNR");
    }

    @Test
    void cancelBooking_passengerNotOwner_accessDenied() {
        when(userContext.userId()).thenReturn("USR-000009");
        when(bookingRepository.findByPnrAndUserUserId("PNR001", "USR-000009")).thenReturn(Optional.empty());
        assertThat(tool.cancelBooking("PNR001")).contains("Access denied");
    }

    @Test
    void cancelBooking_notFound_returnsError() {
        when(userContext.userId()).thenReturn(null);
        when(bookingRepository.findById("PNR001")).thenReturn(Optional.empty());
        assertThat(tool.cancelBooking("PNR001")).contains("No booking found");
    }

    @Test
    void cancelBooking_alreadyRequested_returnsMessage() {
        when(userContext.userId()).thenReturn(null);
        when(bookingRepository.findById("PNR001")).thenReturn(Optional.of(booking("PNR001", "REFUND_REQUESTED")));
        assertThat(tool.cancelBooking("PNR001")).contains("Refund already requested");
    }

    @Test
    void cancelBooking_alreadyRefunded_returnsMessage() {
        when(userContext.userId()).thenReturn(null);
        when(bookingRepository.findById("PNR001")).thenReturn(Optional.of(booking("PNR001", "REFUNDED")));
        assertThat(tool.cancelBooking("PNR001")).contains("already been refunded");
    }

    @Test
    void cancelBooking_success_setsRefundRequested() {
        when(userContext.userId()).thenReturn(null);
        Booking b = booking("PNR001", "CONFIRMED");
        when(bookingRepository.findById("PNR001")).thenReturn(Optional.of(b));

        String out = tool.cancelBooking("pnr001");

        assertThat(out).contains("Refund requested for PNR PNR001");
        assertThat(b.getStatus()).isEqualTo("REFUND_REQUESTED");
        verify(bookingRepository).save(b);
    }

    @Test
    void addBooking_missingInput_doesNotHitRepository() {
        tool.addBooking(null, null, null);
        verify(seatRepository, never()).findById(any());
    }
}
