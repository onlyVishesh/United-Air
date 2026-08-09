package com.infy.unitedair.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.infy.unitedair.config.ApiRateLimitFilter;
import com.infy.unitedair.config.AuthInterceptor;
import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.config.WebConfig;
import com.infy.unitedair.entity.Flight;
import com.infy.unitedair.entity.FlightStatus;
import com.infy.unitedair.service.FlightManagementService;

@WebMvcTest(controllers = FlightManagementController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = { WebConfig.class,
                ApiRateLimitFilter.class, AuthInterceptor.class })
})
@AutoConfigureMockMvc(addFilters = false)
class FlightManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlightManagementService flightService;
    @MockBean
    private UserContext userContext;

    @Test
    void listFlights_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/flights")).andExpect(status().is(403));
    }

    @Test
    void listFlights_staff_success() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        when(flightService.listAllFlights()).thenReturn(List.of());
        mockMvc.perform(get("/api/flights")).andExpect(status().isOk());
    }

    @Test
    void createFlight_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(post("/api/flights")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is(403));
    }

    @Test
    void createFlight_missingFields_400() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        mockMvc.perform(post("/api/flights")
                .contentType(MediaType.APPLICATION_JSON).content("{\"origin\":\"DEL\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createFlight_success() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        Flight f = new Flight();
        f.setFlightNo("UA401");
        f.setFlightDate(LocalDate.of(2026, 8, 1));
        when(flightService.createFlight(any(Flight.class), anyBoolean())).thenReturn(f);
        mockMvc.perform(post("/api/flights")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flightNo\":\"UA401\",\"flightDate\":\"2026-08-01\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateStatus_blank_400() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        mockMvc.perform(patch("/api/flights/UA401/2026-08-01/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_invalid_400() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        when(flightService.updateFlightStatus(eq("UA401"), any(LocalDate.class), eq("BOGUS")))
                .thenReturn(null);
        mockMvc.perform(patch("/api/flights/UA401/2026-08-01/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_success() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        Flight f = new Flight();
        f.setFlightNo("UA401");
        f.setFlightDate(LocalDate.of(2026, 8, 1));
        f.setStatus(FlightStatus.DELAYED);
        when(flightService.updateFlightStatus(eq("UA401"), any(LocalDate.class), eq("DELAYED")))
                .thenReturn(f);
        mockMvc.perform(patch("/api/flights/UA401/2026-08-01/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELAYED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void addSeat_missingSeatNo_400() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        mockMvc.perform(post("/api/flights/UA401/seats")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listSeats_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/flights/UA401/seats")).andExpect(status().is(403));
    }
}
