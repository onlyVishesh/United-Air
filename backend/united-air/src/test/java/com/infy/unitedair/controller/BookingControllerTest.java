package com.infy.unitedair.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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
import com.infy.unitedair.entity.Booking;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.repository.BookingRepository;
import com.infy.unitedair.repository.UserAccountRepository;

@WebMvcTest(controllers = BookingController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = { WebConfig.class,
                ApiRateLimitFilter.class, AuthInterceptor.class })
})
@AutoConfigureMockMvc(addFilters = false)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingRepository bookingRepository;
    @MockBean
    private UserAccountRepository userAccountRepository;
    @MockBean
    private UserContext userContext;

    private Booking booking() {
        UserAccount u = new UserAccount();
        u.setUserId("USR-1");
        u.setUsername("alice");
        Booking b = new Booking();
        b.setPnr("PNR001");
        b.setFlightNo("UA401");
        b.setFlightDate(LocalDate.of(2026, 8, 1));
        b.setSeatNo("1A");
        b.setFare(new BigDecimal("100"));
        b.setStatus("CONFIRMED");
        b.setUser(u);
        return b;
    }

    @Test
    void myBookings_notLoggedIn_401() throws Exception {
        when(userContext.username()).thenReturn(null);
        mockMvc.perform(get("/api/bookings/my")).andExpect(status().is(401));
    }

    @Test
    void myBookings_success() throws Exception {
        when(userContext.username()).thenReturn("alice");
        UserAccount u = new UserAccount();
        u.setUserId("USR-1");
        when(userAccountRepository.findByUsername("alice")).thenReturn(Optional.of(u));
        when(bookingRepository.findByUserUserId("USR-1")).thenReturn(List.of(booking()));
        mockMvc.perform(get("/api/bookings/my")).andExpect(status().isOk());
    }

    @Test
    void manage_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/bookings/manage")).andExpect(status().is(403));
    }

    @Test
    void manage_staff_success() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        when(bookingRepository.findAllByOrderByBookedAtDesc()).thenReturn(List.of(booking()));
        mockMvc.perform(get("/api/bookings/manage")).andExpect(status().isOk());
    }

    @Test
    void manageOptions_staff_success() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        mockMvc.perform(get("/api/bookings/manage/options")).andExpect(status().isOk());
    }

    @Test
    void updateStatus_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(patch("/api/bookings/PNR001/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().is(403));
    }

    @Test
    void updateStatus_blankStatus_400() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        mockMvc.perform(patch("/api/bookings/PNR001/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_invalidStatus_400() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        mockMvc.perform(patch("/api/bookings/PNR001/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_notFound_404() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        when(bookingRepository.findById("PNR001")).thenReturn(Optional.empty());
        mockMvc.perform(patch("/api/bookings/PNR001/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().is(404));
    }

    @Test
    void updateStatus_success() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        Booking b = booking();
        when(bookingRepository.findById("PNR001")).thenReturn(Optional.of(b));
        when(bookingRepository.save(any(Booking.class))).thenReturn(b);
        mockMvc.perform(patch("/api/bookings/PNR001/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CHECKED_IN\"}"))
                .andExpect(status().isOk());
    }

    private static Booking any(Class<Booking> c) {
        return org.mockito.ArgumentMatchers.any(c);
    }
}
