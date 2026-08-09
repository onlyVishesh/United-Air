package com.infy.unitedair.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.FlightStatus;

import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;

@ExtendWith(MockitoExtension.class)
class FlightSearchToolTest {

    @Mock
    private com.infy.unitedair.service.FlightManagementService flightService;
    @Mock
    private ToolCallTracker toolCallTracker;
    @Mock
    private AuditService auditService;
    @Mock
    private AuditContext auditContext;

    @InjectMocks
    private FlightSearchTool tool;

    @BeforeEach
    void setUp() {
        when(auditContext.sessionId()).thenReturn("sess-1");
        when(auditContext.actorRole()).thenReturn("PASSENGER");
    }

    private Flight flight() {
        Flight f = new Flight();
        f.setFlightNo("UA401");
        f.setFlightDate(LocalDate.of(2026, 8, 1));
        f.setOrigin("DEL");
        f.setDestination("BOM");
        f.setDeparture(LocalDateTime.of(2026, 8, 1, 10, 0));
        f.setArrival(LocalDateTime.of(2026, 8, 1, 12, 0));
        f.setStatus(FlightStatus.SCHEDULED);
        return f;
    }

    @Test
    void listAllFlights_noFlights_returnsEmpty() {
        when(flightService.listAllFlights()).thenReturn(List.of());
        String out = tool.listAllFlights();
        assertThat(out).isEmpty();
        verify(toolCallTracker).record("Flight Search Tool");
        verify(auditService).record(anyString(), anyString(), anyString(), anyString(), anyString(), any());
    }

    @Test
    void listAllFlights_withFlights_returnsFlightNos() {
        when(flightService.listAllFlights()).thenReturn(List.of(flight()));
        String out = tool.listAllFlights();
        assertThat(out).contains("UA401");
        verify(toolCallTracker).record("Flight Search Tool");
        verify(auditService).record(anyString(), anyString(), anyString(), anyString(), anyString(), any());
    }
}
