package com.infy.unitedair.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class SeatId implements Serializable {

    @Column(name = "flight_no", nullable = false, length = 20)
    private String flightNo;

    @Column(name = "seat_no", nullable = false, length = 8)
    private String seatNo;

    public SeatId() {
    }

    public SeatId(String flightNo, String seatNo) {
        this.flightNo = flightNo;
        this.seatNo = seatNo;
    }

    public String getFlightNo() {
        return flightNo;
    }

    public void setFlightNo(String flightNo) {
        this.flightNo = flightNo;
    }

    public String getSeatNo() {
        return seatNo;
    }

    public void setSeatNo(String seatNo) {
        this.seatNo = seatNo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SeatId)) {
            return false;
        }
        SeatId seatId = (SeatId) o;
        return Objects.equals(flightNo, seatId.flightNo)
                && Objects.equals(seatNo, seatId.seatNo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(flightNo, seatNo);
    }
}
