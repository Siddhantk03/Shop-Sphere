package com.shopsphere.serviceregistry.controller;

import com.shopsphere.serviceregistry.config.SecurityConfig;
import com.shopsphere.serviceregistry.dto.RegistryHealthResponse;
import com.shopsphere.serviceregistry.service.RegistryStatusService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RegistryStatusController.class)
@Import(SecurityConfig.class)
class RegistryStatusControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RegistryStatusService registryStatusService;

    @Test
    void shouldRejectUnauthenticatedRegistryStatusRequest() throws Exception {
        mockMvc.perform(get("/api/v1/registry/status"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "REGISTRY_ADMIN")
    void shouldReturnRegistryStatusWhenAuthenticated() throws Exception {
        RegistryHealthResponse response = RegistryHealthResponse.builder()
                .status("UP")
                .registeredApplicationCount(1)
                .totalInstanceCount(2)
                .services(List.of(
                        RegistryHealthResponse.RegisteredServiceSummary.builder()
                                .serviceName("PRODUCT-SERVICE")
                                .instanceCount(2)
                                .instanceIds(List.of("product-1", "product-2"))
                                .build()
                ))
                .timestamp(Instant.parse("2026-11-30T12:00:00Z"))
                .build();

        when(registryStatusService.getRegistryStatus()).thenReturn(response);

        mockMvc.perform(get("/api/v1/registry/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.registeredApplicationCount").value(1))
                .andExpect(jsonPath("$.totalInstanceCount").value(2))
                .andExpect(jsonPath("$.services[0].serviceName").value("PRODUCT-SERVICE"));
    }
}
