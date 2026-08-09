package com.infy.unitedair.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.infy.unitedair.dto.ChatResponse;
import com.infy.unitedair.service.AuditService;
import com.infy.unitedair.service.ChatService;
import com.infy.unitedair.service.RequestAuditService;
import com.infy.unitedair.service.SessionService;

@WebMvcTest(controllers = ChatController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = { WebConfig.class,
                ApiRateLimitFilter.class, AuthInterceptor.class })
})
@AutoConfigureMockMvc(addFilters = false)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatService chatService;
    @MockBean
    private SessionService sessionService;
    @MockBean
    private UserContext userContext;
    @MockBean
    private RequestAuditService requestAuditService;
    @MockBean
    private AuditService auditService;

    @Test
    void chat_returnsResponse() throws Exception {
        ChatResponse resp = new ChatResponse();
        resp.setSessionId("sess-1");
        resp.setAnswer("Hello!");
        when(chatService.handleChat(any())).thenReturn(resp);

        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"hi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Hello!"));
    }

    @Test
    void history_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/audit/sess-1")).andExpect(status().is(403));
    }

    @Test
    void history_staff_success() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        when(sessionService.history("sess-1")).thenReturn(java.util.List.of());
        when(requestAuditService.query("sess-1")).thenReturn(java.util.List.of());
        when(auditService.query("sess-1", null, null, null)).thenReturn(java.util.List.of());
        mockMvc.perform(get("/api/audit/sess-1")).andExpect(status().isOk());
    }

    @Test
    void allHistory_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/audit")).andExpect(status().is(403));
    }

    @Test
    void allHistory_admin_success() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        when(sessionService.allHistories()).thenReturn(java.util.Map.of());
        mockMvc.perform(get("/api/audit")).andExpect(status().isOk());
    }

    @Test
    void endSession_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(delete("/api/audit/sess-1")).andExpect(status().is(403));
    }

    @Test
    void endSession_staff_204() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        when(sessionService.clear("sess-1")).thenReturn(true);
        mockMvc.perform(delete("/api/audit/sess-1")).andExpect(status().isNoContent());
    }
}
