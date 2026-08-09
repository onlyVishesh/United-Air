package com.infy.unitedair.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.infy.unitedair.entity.Escalation;
import com.infy.unitedair.repository.EscalationRepository;

@WebMvcTest(controllers = EscalationController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = { WebConfig.class,
                ApiRateLimitFilter.class, AuthInterceptor.class })
})
@AutoConfigureMockMvc(addFilters = false)
class EscalationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EscalationRepository escalationRepository;
    @MockBean
    private UserContext userContext;

    @Test
    void list_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/escalations")).andExpect(status().is(403));
    }

    @Test
    void list_staff_success() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        when(escalationRepository.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/api/escalations")).andExpect(status().isOk());
    }

    @Test
    void list_invalidStatus_400() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        mockMvc.perform(get("/api/escalations").param("status", "BOGUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(patch("/api/escalations/1/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().is(403));
    }

    @Test
    void updateStatus_missingStatus_400() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        mockMvc.perform(patch("/api/escalations/1/status")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_invalidStatus_400() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        mockMvc.perform(patch("/api/escalations/1/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_notFound_404() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        when(escalationRepository.findById(1L)).thenReturn(Optional.empty());
        mockMvc.perform(patch("/api/escalations/1/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().is(404));
    }

    @Test
    void updateStatus_success() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        Escalation e = new Escalation();
        e.setEscalationId(1L);
        e.setStatus("OPEN");
        when(escalationRepository.findById(1L)).thenReturn(Optional.of(e));
        when(escalationRepository.save(any(Escalation.class))).thenReturn(e);
        mockMvc.perform(patch("/api/escalations/1/status")
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());
    }
}
