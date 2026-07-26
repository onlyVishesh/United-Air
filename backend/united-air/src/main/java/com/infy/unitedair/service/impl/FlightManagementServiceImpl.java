package com.infy.unitedair.service.impl;

import com.infy.unitedair.entity.*;
import com.infy.unitedair.repository.FlightRepository;
import com.infy.unitedair.repository.SeatRepository;
import com.infy.unitedair.service.FlightManagementService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class FlightManagementServiceImpl implements FlightManagementService {

    private final FlightRepository flightRepository;
    private final SeatRepository seatRepository;

    public FlightManagementServiceImpl(FlightRepository flightRepository, SeatRepository seatRepository) {
        this.flightRepository = flightRepository;
        this.seatRepository = seatRepository;
    }

    @Override
    public List<Flight> listAllFlights() {
        return flightRepository.findAll();
    }

    @Override
    public Flight getFlight(String flightNo, LocalDate flightDate) {
        return flightRepository.findById(flightNo)
                .filter(f -> f.getFlightDate() != null && f.getFlightDate().equals(flightDate))
                .orElse(null);
    }

    @Override
    public Flight createFlight(Flight flight, boolean createDefaultSeats) {
        Flight saved = flightRepository.save(flight);
        if (createDefaultSeats) {
            // Create a small default seat map: 2 business, 4 premium-economy, 10 economy
            List<Seat> defaults = new ArrayList<>();
            for (int i = 1; i <= 2; i++) {
                Seat s = new Seat();
                s.setId(new SeatId(saved.getFlightNo(), "B" + i));
                s.setSeatClass(SeatClass.BUSINESS);
                s.setFare(BigDecimal.valueOf(1000 + i * 10));
                defaults.add(s);
            }
            for (int i = 1; i <= 4; i++) {
                Seat s = new Seat();
                s.setId(new SeatId(saved.getFlightNo(), "P" + i));
                s.setSeatClass(SeatClass.PREM_ECO);
                s.setFare(BigDecimal.valueOf(600 + i * 5));
                defaults.add(s);
            }
            for (int i = 1; i <= 10; i++) {
                Seat s = new Seat();
                s.setId(new SeatId(saved.getFlightNo(), "E" + i));
                s.setSeatClass(SeatClass.ECO);
                s.setFare(BigDecimal.valueOf(200 + i * 2));
                defaults.add(s);
            }
            seatRepository.saveAll(defaults);
        }
        return saved;
    }

    @Override
    public void deleteFlight(String flightNo, LocalDate flightDate) {
        Flight f = getFlight(flightNo, flightDate);
        if (f != null) {
            flightRepository.deleteById(flightNo);
        }
    }

    @Override
    public Flight updateFlightStatus(String flightNo, LocalDate flightDate, String status) {
        Flight f = getFlight(flightNo, flightDate);
        if (f == null) return null;
        try {
            f.setStatus(FlightStatus.valueOf(status));
        } catch (IllegalArgumentException ex) {
            return null;
        }
        return flightRepository.save(f);
    }

    @Override
    public Seat addSeat(String flightNo, String seatNo, String seatClass, BigDecimal fare) {
        Seat s = new Seat();
        s.setId(new SeatId(flightNo, seatNo));
        try {
            s.setSeatClass(SeatClass.valueOf(seatClass));
        } catch (IllegalArgumentException ex) {
            s.setSeatClass(SeatClass.ECO);
        }
        s.setFare(fare == null ? BigDecimal.ZERO : fare);
        return seatRepository.save(s);
    }

    @Override
    public void removeSeat(String flightNo, String seatNo) {
        SeatId id = new SeatId(flightNo, seatNo);
        seatRepository.deleteById(id);
    }

    @Override
    public List<Seat> listSeatsForFlight(String flightNo) {
        return seatRepository.findByIdFlightNo(flightNo);
    }
}
