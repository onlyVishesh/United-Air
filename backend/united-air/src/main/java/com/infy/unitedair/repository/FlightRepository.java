package com.infy.unitedair.repository;

import com.infy.unitedair.entity.Flight;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FlightRepository extends JpaRepository<Flight, String> {

    List<Flight> findByOriginIgnoreCaseAndDestinationIgnoreCaseAndFlightDateOrderByDepartureAsc(
            String origin,
            String destination,
            LocalDate flightDate
    );
}
