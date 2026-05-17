package com.csm.paas.application.service;

import com.csm.paas.domain.service.ServiceDefinition;
import com.csm.paas.domain.service.ServiceRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ServiceCatalogAppService {

    private final ServiceRepository serviceRepository;

    public ServiceCatalogAppService(ServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    public ServiceDefinition create(ServiceDefinition service) {
        return serviceRepository.create(service);
    }

    public List<ServiceDefinition> listByNamespace(String namespace) {
        return serviceRepository.listByNamespace(namespace);
    }

    public ServiceDefinition get(String namespace, String name) {
        return serviceRepository.findByNamespaceAndName(namespace, name).orElseThrow(() -> new RuntimeException("Service not found"));
    }
}
