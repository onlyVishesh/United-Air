package com.infy.unitedair.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.infy.unitedair.config.JwtService;
import com.infy.unitedair.config.PasswordHashService;
import com.infy.unitedair.config.WebConfig;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.entity.UserRole;
import com.infy.unitedair.repository.UserAccountRepository;

@WebMvcTest(controllers = AuthController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = { WebConfig.class,
                ApiRateLimitFilter.class, AuthInterceptor.class })
})
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserAccountRepository userAccountRepository;
    @MockBean
    private PasswordHashService passwordHashService;
    @MockBean
    private JwtService jwtService;

    private UserAccount user() {
        UserAccount u = new UserAccount();
        u.setUserId("USR-1");
        u.setUsername("alice");
        u.setPassword("hashed");
        u.setRole(UserRole.PASSENGER);
        return u;
    }

    @Test
    void register_missingFields_400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_existingUsername_409() throws Exception {
        when(userAccountRepository.existsByUsername("alice")).thenReturn(true);
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"pw\"}"))
                .andExpect(status().is(409));
    }

    @Test
    void register_success_returnsToken() throws Exception {
        when(userAccountRepository.existsByUsername("bob")).thenReturn(false);
        when(passwordHashService.hash("pw")).thenReturn("hashed");
        when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(anyString(), anyString(), anyString())).thenReturn("jwt-token");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"bob\",\"password\":\"pw\",\"role\":\"STAFF\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    void login_invalidCredentials_401() throws Exception {
        when(userAccountRepository.findByUsername("alice")).thenReturn(Optional.empty());
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"wrong\"}"))
                .andExpect(status().is(401));
    }

    @Test
    void login_success_returnsToken() throws Exception {
        when(userAccountRepository.findByUsername("alice")).thenReturn(Optional.of(user()));
        when(passwordHashService.matches("pw", "hashed")).thenReturn(true);
        when(jwtService.generateToken(anyString(), anyString(), anyString())).thenReturn("jwt-token");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"pw\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }
}
