package com.shopsphere.serviceregistry.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record RegistryHealthResponse(
        String status,
        int registeredApplicationCount,
        int totalInstanceCount,
        List<RegisteredServiceSummary> services,
        Instant timestamp
) {
    @Builder
    public record RegisteredServiceSummary(
            String serviceName,
            int instanceCount,
            List<String> instanceIds
    ) {
    }
}
