package com.infy.unitedair.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class FlightCreateRequest {
    private String flightNo;
    private LocalDate flightDate;
    private String origin;
    private String destination;
    private LocalDateTime departure;
    private LocalDateTime arrival;
    private boolean createDefaultSeats = true;

    public String getFlightNo() {
        return flightNo;
    }

    public void setFlightNo(String flightNo) {
        this.flightNo = flightNo;
    }

    public LocalDate getFlightDate() {
        return flightDate;
    }

    public void setFlightDate(LocalDate flightDate) {
        this.flightDate = flightDate;
    }

    public String getOrigin() {
        return origin;
    }

    public void setOrigin(String origin) {
        this.origin = origin;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public LocalDateTime getDeparture() {
        return departure;
    }

    public void setDeparture(LocalDateTime departure) {
        this.departure = departure;
    }

    public LocalDateTime getArrival() {
        return arrival;
    }

    public void setArrival(LocalDateTime arrival) {
        this.arrival = arrival;
    }

    public boolean isCreateDefaultSeats() {
        return createDefaultSeats;
    }

    public void setCreateDefaultSeats(boolean createDefaultSeats) {
        this.createDefaultSeats = createDefaultSeats;
    }
}
