package com.shopsphere.serviceregistry.service.impl;

import com.netflix.appinfo.InstanceInfo;
import com.netflix.discovery.shared.Application;
import com.netflix.eureka.EurekaServerContext;
import com.netflix.eureka.EurekaServerContextHolder;
import com.shopsphere.serviceregistry.dto.RegistryHealthResponse;
import com.shopsphere.serviceregistry.service.RegistryStatusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class RegistryStatusServiceImpl implements RegistryStatusService {

    @Override
    public RegistryHealthResponse getRegistryStatus() {
        EurekaServerContext serverContext = EurekaServerContextHolder.getInstance().getServerContext();
        if (serverContext == null || serverContext.getRegistry() == null) {
            log.warn("Eureka server context is not initialized yet");
            return RegistryHealthResponse.builder()
                    .status("INITIALIZING")
                    .registeredApplicationCount(0)
                    .totalInstanceCount(0)
                    .services(Collections.emptyList())
                    .timestamp(Instant.now())
                    .build();
        }

        List<Application> applications = serverContext.getRegistry().getApplications().getRegisteredApplications();
        List<RegistryHealthResponse.RegisteredServiceSummary> summaries = applications.stream()
                .map(app -> RegistryHealthResponse.RegisteredServiceSummary.builder()
                        .serviceName(app.getName())
                        .instanceCount(app.getInstances().size())
                        .instanceIds(app.getInstances().stream()
                                .map(InstanceInfo::getInstanceId)
                                .toList())
                        .build())
                .toList();

        int totalInstances = summaries.stream()
                .mapToInt(RegistryHealthResponse.RegisteredServiceSummary::instanceCount)
                .sum();

        log.debug("Registry status queried: {} applications, {} total instances", summaries.size(), totalInstances);
        return RegistryHealthResponse.builder()
                .status("UP")
                .registeredApplicationCount(summaries.size())
                .totalInstanceCount(totalInstances)
                .services(summaries)
                .timestamp(Instant.now())
                .build();
    }
}
