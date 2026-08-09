package com.infy.unitedair.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.infy.unitedair.config.ApiRateLimitFilter;
import com.infy.unitedair.config.AuthInterceptor;
import com.infy.unitedair.config.UserContext;
import com.infy.unitedair.config.WebConfig;
import com.infy.unitedair.service.KBDocumentRegistry;
import com.infy.unitedair.service.KBService;

@WebMvcTest(controllers = KBController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = { WebConfig.class,
                ApiRateLimitFilter.class, AuthInterceptor.class })
})
@AutoConfigureMockMvc(addFilters = false)
class KBControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private KBService kbService;
    @MockBean
    private KBDocumentRegistry documentRegistry;
    @MockBean
    private UserContext userContext;

    @Test
    void ingest_nonAdmin_403() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        MockMultipartFile file = new MockMultipartFile("file", "policy.pdf", "application/pdf", "data".getBytes());
        mockMvc.perform(multipart("/api/kb/ingest").file(file))
                .andExpect(status().is(403));
    }

    @Test
    void ingest_unsupportedType_400() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        MockMultipartFile file = new MockMultipartFile("file", "policy.txt", "text/plain", "data".getBytes());
        mockMvc.perform(multipart("/api/kb/ingest").file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listDocuments_passenger_403() throws Exception {
        when(userContext.role()).thenReturn("PASSENGER");
        mockMvc.perform(get("/api/kb/documents")).andExpect(status().is(403));
    }

    @Test
    void listDocuments_staff_success() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        when(documentRegistry.list()).thenReturn(List.of());
        mockMvc.perform(get("/api/kb/documents")).andExpect(status().isOk());
    }

    @Test
    void deleteDocument_nonAdmin_403() throws Exception {
        when(userContext.role()).thenReturn("AIRLINE_STAFF");
        mockMvc.perform(delete("/api/kb/documents/doc-1")).andExpect(status().is(403));
    }

    @Test
    void deleteDocument_notFound_404() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        when(kbService.deleteDocument("doc-1")).thenReturn(false);
        mockMvc.perform(delete("/api/kb/documents/doc-1")).andExpect(status().is(404));
    }

    @Test
    void deleteDocument_success_204() throws Exception {
        when(userContext.role()).thenReturn("ADMIN");
        when(kbService.deleteDocument("doc-1")).thenReturn(true);
        mockMvc.perform(delete("/api/kb/documents/doc-1")).andExpect(status().isNoContent());
    }
}
