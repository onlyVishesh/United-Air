package com.infy.unitedair.tools;

import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.service.FlightManagementService;
import com.infy.unitedair.service.AuditContext;
import com.infy.unitedair.service.AuditService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.time.format.DateTimeFormatter;

@Component
public class FlightSearchTool {

    private final FlightManagementService flightService;
    private final ToolCallTracker toolCallTracker;
    private final AuditService auditService;
    private final AuditContext auditContext;

    private static final DateTimeFormatter OUTPUT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public FlightSearchTool(FlightManagementService flightService,
                            ToolCallTracker toolCallTracker, AuditService auditService,
                            AuditContext auditContext) {
        this.flightService = flightService;
        this.toolCallTracker = toolCallTracker;
        this.auditService = auditService;
        this.auditContext = auditContext;
    }

    /**
     * Tool name: Flight Search Tool
     * Purpose: Queries the GDS/NDC for live flight availability, pricing, cabin class options, and seat maps by route and travel date
     * Invoked when: Passenger or Staff asks for available flights, fares, or real-time seat counts
     */
    @Tool(name = "FlightSearchTool", description = "Returns a newline-separated list of all flights in the system, with each flight's details formatted as: flightNo | flightDate | origin -> destination | departure: yyyy-MM-dd HH:mm | arrival: yyyy-MM-dd HH:mm | status. If no flights are available, returns an empty string.")
    public String listAllFlights() {
        toolCallTracker.record("Flight Search Tool");
        List<Flight> flights = flightService.listAllFlights();
        if (flights == null || flights.isEmpty()) {
            auditService.record(auditContext.sessionId(), "Flight Search Tool",
                    "{\"action\":\"LIST_ALL_FLIGHTS\"}", "", auditContext.actorRole(), null);
            return "";
        }

        StringBuilder result = new StringBuilder();
        for (Flight flight : flights) {
            if (flight == null) continue;
            String dep = flight.getDeparture() != null ? flight.getDeparture().format(OUTPUT_FORMAT) : "N/A";
            String arr = flight.getArrival() != null ? flight.getArrival().format(OUTPUT_FORMAT) : "N/A";
            result.append("- ")
                    .append(flight.getFlightNo() == null ? "N/A" : flight.getFlightNo())
                    .append(" | ")
                    .append(flight.getFlightDate() == null ? "N/A" : flight.getFlightDate())
                    .append(" | ")
                    .append(flight.getOrigin() == null ? "" : flight.getOrigin())
                    .append(" -> ")
                    .append(flight.getDestination() == null ? "" : flight.getDestination())
                    .append(" | departure: ")
                    .append(dep)
                    .append(" | arrival: ")
                    .append(arr)
                    .append(" | status: ")
                    .append(flight.getStatus() == null ? "" : flight.getStatus())
                    .append('\n');
        }
        String out = result.toString().trim();
        auditService.record(auditContext.sessionId(), "Flight Search Tool",
                "{\"action\":\"LIST_ALL_FLIGHTS\"}", out, auditContext.actorRole(), null);
        return out;
    }

    

}
