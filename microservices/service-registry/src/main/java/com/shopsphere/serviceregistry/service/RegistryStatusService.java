package com.shopsphere.serviceregistry.service;

import com.shopsphere.serviceregistry.dto.RegistryHealthResponse;

public interface RegistryStatusService {

    RegistryHealthResponse getRegistryStatus();
}
