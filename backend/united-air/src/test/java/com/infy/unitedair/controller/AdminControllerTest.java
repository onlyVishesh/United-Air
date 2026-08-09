package com.infy.unitedair.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.web.servlet.MockMvc;

import com.infy.unitedair.config.ApiRateLimitFilter;
import com.infy.unitedair.config.AuthInterceptor;
import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.config.WebConfig;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.entity.UserRole;
import com.infy.unitedair.repository.UserAccountRepository;
import com.infy.unitedair.service.AuditService;

@WebMvcTest(controllers = AdminController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = { WebConfig.class,
                ApiRateLimitFilter.class, AuthInterceptor.class })
})
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserAccountRepository userAccountRepository;
    @MockBean
    private UserContext userContext;
    @MockBean
    private AuditService auditService;

    @Test
    void listUsers_nonAdmin_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/admin/users")).andExpect(status().is(403));
    }

    @Test
    void listUsers_admin_success() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        UserAccount u = new UserAccount();
        u.setUserId("USR-1");
        u.setUsername("alice");
        u.setRole(UserRole.PASSENGER);
        when(userAccountRepository.findAll()).thenReturn(List.of(u));
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isOk());
    }

    @Test
    void metrics_nonAdmin_403() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        mockMvc.perform(get("/api/admin/metrics/conversations")).andExpect(status().is(403));
    }

    @Test
    void metrics_admin_success() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        when(auditService.query(null, null, null, null)).thenReturn(List.of());
        mockMvc.perform(get("/api/admin/metrics/conversations")).andExpect(status().isOk());
    }
}
