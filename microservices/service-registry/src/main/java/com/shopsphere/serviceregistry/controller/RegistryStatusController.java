package com.shopsphere.serviceregistry.controller;

import com.shopsphere.serviceregistry.dto.RegistryHealthResponse;
import com.shopsphere.serviceregistry.service.RegistryStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/registry")
@RequiredArgsConstructor
public class RegistryStatusController {

    private final RegistryStatusService registryStatusService;

    @GetMapping("/status")
    public ResponseEntity<RegistryHealthResponse> getRegistryStatus() {
        return ResponseEntity.ok(registryStatusService.getRegistryStatus());
    }
}
