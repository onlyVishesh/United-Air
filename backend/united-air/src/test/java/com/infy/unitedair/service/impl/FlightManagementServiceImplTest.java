package com.infy.unitedair.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.FlightStatus;
import com.infy.unitedair.entity.Seat;
import com.infy.unitedair.entity.SeatClass;
import com.infy.unitedair.entity.SeatId;
import com.infy.unitedair.repository.FlightRepository;
import com.infy.unitedair.repository.SeatRepository;

@ExtendWith(MockitoExtension.class)
class FlightManagementServiceImplTest {

    @Mock
    private FlightRepository flightRepository;
    @Mock
    private SeatRepository seatRepository;

    @InjectMocks
    private FlightManagementServiceImpl service;

    private Flight flight() {
        Flight f = new Flight();
        f.setFlightNo("UA401");
        f.setFlightDate(LocalDate.of(2026, 8, 1));
        f.setStatus(FlightStatus.SCHEDULED);
        return f;
    }

    @Test
    void listAllFlights_delegates() {
        when(flightRepository.findAll()).thenReturn(List.of(flight()));
        assertThat(service.listAllFlights()).hasSize(1);
    }

    @Test
    void getFlight_found() {
        when(flightRepository.findById("UA401")).thenReturn(Optional.of(flight()));
        assertThat(service.getFlight("UA401", LocalDate.of(2026, 8, 1))).isNotNull();
    }

    @Test
    void getFlight_notFound_null() {
        when(flightRepository.findById(any(String.class))).thenReturn(Optional.empty());
        assertThat(service.getFlight("X", LocalDate.now())).isNull();
    }

    @Test
    void createFlight_withDefaultSeats_saves16() {
        when(flightRepository.save(any(Flight.class))).thenAnswer(inv -> inv.getArgument(0));

        service.createFlight(flight(), true);

        verify(seatRepository).saveAll(argThatHasSize(16));
    }

    @Test
    void createFlight_withoutSeats_noSeatSave() {
        when(flightRepository.save(any(Flight.class))).thenAnswer(inv -> inv.getArgument(0));
        service.createFlight(flight(), false);
        verify(seatRepository, org.mockito.Mockito.never()).saveAll(anyList());
    }

    @Test
    void deleteFlight_delegates() {
        when(flightRepository.findById("UA401")).thenReturn(Optional.of(flight()));
        service.deleteFlight("UA401", LocalDate.of(2026, 8, 1));
        verify(flightRepository).deleteById("UA401");
    }

    @Test
    void updateFlightStatus_valid() {
        when(flightRepository.findById(any(String.class))).thenReturn(Optional.of(flight()));
        when(flightRepository.save(any(Flight.class))).thenAnswer(inv -> inv.getArgument(0));

        Flight f = service.updateFlightStatus("UA401", LocalDate.of(2026, 8, 1), "DELAYED");

        assertThat(f.getStatus()).isEqualTo(FlightStatus.DELAYED);
    }

    @Test
    void updateFlightStatus_flightNotFound_null() {
        when(flightRepository.findById(any(String.class))).thenReturn(Optional.empty());
        assertThat(service.updateFlightStatus("X", LocalDate.now(), "DELAYED")).isNull();
    }

    @Test
    void updateFlightStatus_invalidStatus_null() {
        when(flightRepository.findById(any(String.class))).thenReturn(Optional.of(flight()));
        assertThat(service.updateFlightStatus("UA401", LocalDate.of(2026, 8, 1), "BOGUS")).isNull();
    }

    @Test
    void addSeat_validClass() {
        when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> inv.getArgument(0));
        Seat s = service.addSeat("UA401", "1A", "BUSINESS", new BigDecimal("500"));
        assertThat(s.getSeatClass()).isEqualTo(SeatClass.BUSINESS);
        assertThat(s.getFare()).isEqualByComparingTo("500");
    }

    @Test
    void addSeat_invalidClass_defaultsEco_andNullFareZero() {
        when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> inv.getArgument(0));
        Seat s = service.addSeat("UA401", "1A", "BOGUS", null);
        assertThat(s.getSeatClass()).isEqualTo(SeatClass.ECO);
        assertThat(s.getFare()).isEqualByComparingTo("0");
    }

    @Test
    void removeSeat_delegates() {
        service.removeSeat("UA401", "1A");
        verify(seatRepository).deleteById(new SeatId("UA401", "1A"));
    }

    @Test
    void listSeatsForFlight_delegates() {
        when(seatRepository.findByIdFlightNo("UA401")).thenReturn(List.of(new Seat()));
        assertThat(service.listSeatsForFlight("UA401")).hasSize(1);
    }

    @SuppressWarnings("unchecked")
    private static List<Seat> argThatHasSize(int size) {
        return org.mockito.ArgumentMatchers.argThat(list -> list != null && ((List<Seat>) list).size() == size);
    }
}
