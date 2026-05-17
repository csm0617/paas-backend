package com.csm.paas.domain.service;

import java.util.List;
import java.util.Optional;

public interface ServiceRepository {
    ServiceDefinition create(ServiceDefinition service);
    Optional<ServiceDefinition> findByNamespaceAndName(String namespace, String name);
    Optional<ServiceDefinition> findById(String id);
    List<ServiceDefinition> listByNamespace(String namespace);
    List<ServiceDefinition> listAll();
    void updateCurrentRelease(String id, String versionName, String image, int replicas);
    void delete(String namespace, String name);
}
