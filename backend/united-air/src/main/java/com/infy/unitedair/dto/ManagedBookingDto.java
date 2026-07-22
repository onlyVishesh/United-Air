package com.infy.unitedair.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ManagedBookingDto {
    private String pnr;
    private String userId;
    private String username;
    private String flightNo;
    private LocalDate flightDate;
    private String seatNo;
    private BigDecimal fare;
    private String status;
    private LocalDateTime bookedAt;
    private LocalDateTime updatedAt;

    public ManagedBookingDto() {
    }

    public ManagedBookingDto(String pnr, String userId, String username, String flightNo, LocalDate flightDate,
            String seatNo, BigDecimal fare, String status, LocalDateTime bookedAt,
            LocalDateTime updatedAt) {
        this.pnr = pnr;
        this.userId = userId;
        this.username = username;
        this.flightNo = flightNo;
        this.flightDate = flightDate;
        this.seatNo = seatNo;
        this.fare = fare;
        this.status = status;
        this.bookedAt = bookedAt;
        this.updatedAt = updatedAt;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    public void setBookedAt(LocalDateTime bookedAt) {
        this.bookedAt = bookedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}