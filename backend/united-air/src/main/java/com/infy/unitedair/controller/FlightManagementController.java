package com.infy.unitedair.controller;

import com.infy.unitedair.dto.FlightCreateRequest;
import com.infy.unitedair.dto.SeatRequest;
import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.Seat;
import com.infy.unitedair.service.FlightManagementService;
import com.infy.unitedair.config.UserContext;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/flights")
@SecurityRequirement(name = "bearerAuth")
public class FlightManagementController {

    private final FlightManagementService flightService;
    private final UserContext userContext;

    public FlightManagementController(FlightManagementService flightService, UserContext userContext) {
        this.flightService = flightService;
        this.userContext = userContext;
    }

    private boolean isStaffOrAdmin() {
        String role = userContext.role();
        return "AIRLINE_STAFF".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    @GetMapping
    public ResponseEntity<List<Flight>> listFlights() {
        if (!isStaffOrAdmin()) return ResponseEntity.status(403).body(null);
        return ResponseEntity.ok(flightService.listAllFlights());
    }

    @GetMapping("/{flightNo}/seats")
    public ResponseEntity<?> listSeats(@PathVariable String flightNo) {
        if (!isStaffOrAdmin()) return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        return ResponseEntity.ok(flightService.listSeatsForFlight(flightNo));
    }

    @PostMapping
    public ResponseEntity<?> createFlight(@RequestBody FlightCreateRequest req) {
        if (!isStaffOrAdmin()) return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        if (req == null || req.getFlightNo() == null || req.getFlightDate() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "flightNo and flightDate are required"));
        }
        Flight f = new Flight();
        f.setFlightNo(req.getFlightNo());
        f.setFlightDate(req.getFlightDate());
        f.setOrigin(req.getOrigin());
        f.setDestination(req.getDestination());
        f.setDeparture(req.getDeparture());
        f.setArrival(req.getArrival());
        Flight saved = flightService.createFlight(f, req.isCreateDefaultSeats());
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{flightNo}/{flightDate}")
    public ResponseEntity<?> deleteFlight(@PathVariable String flightNo,
                                          @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate flightDate) {
        if (!isStaffOrAdmin()) return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        flightService.deleteFlight(flightNo, flightDate);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    @PatchMapping("/{flightNo}/{flightDate}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String flightNo,
                                          @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate flightDate,
                                          @RequestBody Map<String, String> body) {
        if (!isStaffOrAdmin()) return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        String status = body == null ? null : body.get("status");
        if (status == null || status.isBlank()) return ResponseEntity.badRequest().body(Map.of("error", "status required"));
        Flight updated = flightService.updateFlightStatus(flightNo, flightDate, status.trim().toUpperCase());
        if (updated == null) return ResponseEntity.badRequest().body(Map.of("error", "invalid status or flight not found"));
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{flightNo}/seats")
    public ResponseEntity<?> addSeat(@PathVariable String flightNo, @RequestBody SeatRequest req) {
        if (!isStaffOrAdmin()) return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        if (req == null || req.getSeatNo() == null) return ResponseEntity.badRequest().body(Map.of("error", "seatNo required"));
        Seat saved = flightService.addSeat(flightNo, req.getSeatNo(), req.getSeatClass(), req.getFare());
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{flightNo}/seats/{seatNo}")
    public ResponseEntity<?> removeSeat(@PathVariable String flightNo, @PathVariable String seatNo) {
        if (!isStaffOrAdmin()) return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        flightService.removeSeat(flightNo, seatNo);
        return ResponseEntity.ok(Map.of("deleted", true));
    }
}
