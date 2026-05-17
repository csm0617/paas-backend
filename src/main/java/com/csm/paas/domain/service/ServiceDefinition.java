package com.csm.paas.domain.service;

import java.util.List;

public record ServiceDefinition(
        String id,
        String namespace,
        String name,
        String description,
        String protocol,
        String currentVersion,
        String currentImage,
        int desiredReplicas,
        ServiceStatus status,
        int readyReplicas,
        List<ServicePort> ports
) {
    public static ServiceDefinition create(String id, String namespace, String name, String description, String protocol, List<ServicePort> ports) {
        return new ServiceDefinition(id, namespace, name, description, protocol, null, null, 0, ServiceStatus.PENDING, 0, ports);
    }

    public static ServiceDefinition restore(String id, String namespace, String name, String description, String protocol, String currentVersion, String currentImage, int desiredReplicas, ServiceStatus status, int readyReplicas, List<ServicePort> ports) {
        return new ServiceDefinition(id, namespace, name, description, protocol, currentVersion, currentImage, desiredReplicas, status, readyReplicas, ports);
    }

    public ServiceDefinition withRuntime(ServiceStatus status, int readyReplicas) {
        return new ServiceDefinition(id, namespace, name, description, protocol, currentVersion, currentImage, desiredReplicas, status, readyReplicas, ports);
    }

    public ServiceDefinition withCurrentRelease(String version, String image, int replicas) {
        return new ServiceDefinition(id, namespace, name, description, protocol, version, image, replicas, status, readyReplicas, ports);
    }
}
