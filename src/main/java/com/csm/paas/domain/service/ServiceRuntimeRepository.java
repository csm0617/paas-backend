package com.csm.paas.domain.service;

import io.fabric8.kubernetes.api.model.Pod;

import java.util.List;
import java.util.Map;

public interface ServiceRuntimeRepository {
    void deploy(String namespace, String serviceName, String image, int replicas,
                String requestsCpu, String requestsMemory, String limitsCpu, String limitsMemory,
                List<ServicePort> ports, Map<String, String> env);
    void scale(String namespace, String serviceName, int replicas);
    void updateImage(String namespace, String serviceName, String image);
    void restart(String namespace, String serviceName);
    void rollback(String namespace, String serviceName);
    void delete(String namespace, String serviceName);
    int getReadyReplicas(String namespace, String serviceName);
    int getTotalReplicas(String namespace, String serviceName);
    ServiceStatus computeStatus(String namespace, String serviceName);
    List<Pod> getPods(String namespace, String serviceName);
}
