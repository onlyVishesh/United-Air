package com.infy.unitedair.service;

import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.Seat;

import java.time.LocalDate;
import java.util.List;

public interface FlightManagementService {

    List<Flight> listAllFlights();

    Flight getFlight(String flightNo, LocalDate flightDate);

    Flight createFlight(Flight flight, boolean createDefaultSeats);

    void deleteFlight(String flightNo, LocalDate flightDate);

    Flight updateFlightStatus(String flightNo, LocalDate flightDate, String status);

    Seat addSeat(String flightNo, String seatNo, String seatClass, java.math.BigDecimal fare);

    void removeSeat(String flightNo, String seatNo);

    List<Seat> listSeatsForFlight(String flightNo);
}
