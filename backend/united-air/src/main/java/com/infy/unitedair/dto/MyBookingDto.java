package com.infy.unitedair.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class MyBookingDto {
    private String pnr;
    private String flightNo;
    private LocalDate flightDate;
    private String seatNo;
    private BigDecimal fare;
    private String status;

    public MyBookingDto() {
    }

    public MyBookingDto(String pnr, String flightNo, LocalDate flightDate, String seatNo, BigDecimal fare, String status) {
        this.pnr = pnr;
        this.flightNo = flightNo;
        this.flightDate = flightDate;
        this.seatNo = seatNo;
        this.fare = fare;
        this.status = status;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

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

    public String getSeatNo() {
        return seatNo;
    }

    public void setSeatNo(String seatNo) {
        this.seatNo = seatNo;
    }

    public BigDecimal getFare() {
        return fare;
    }

    public void setFare(BigDecimal fare) {
        this.fare = fare;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
