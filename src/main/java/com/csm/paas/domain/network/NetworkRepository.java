package com.csm.paas.domain.network;

import java.util.List;
import java.util.Optional;

public interface NetworkRepository {
    List<K8sService> listServices(String namespace);
    Optional<K8sService> getService(String namespace, String name);
    K8sService createService(String namespace, ServiceSpec spec);
    boolean deleteService(String namespace, String name);
    boolean isNodePortAvailable(String namespace, int nodePort);

    List<K8sIngress> listIngresses(String namespace);
    Optional<K8sIngress> getIngress(String namespace, String name);
    K8sIngress createIngress(String namespace, IngressSpec spec);
    boolean deleteIngress(String namespace, String name);
}
