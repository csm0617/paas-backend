package com.csm.paas.domain.network;

import com.csm.paas.application.dto.CreateIngressCommand;
import com.csm.paas.application.dto.CreateServiceCommand;

import java.util.List;
import java.util.Optional;

public interface NetworkRepository {
    List<K8sService> listServices(String namespace);
    Optional<K8sService> getService(String namespace, String name);
    K8sService createService(String namespace, CreateServiceCommand command);
    boolean deleteService(String namespace, String name);

    List<K8sIngress> listIngresses(String namespace);
    Optional<K8sIngress> getIngress(String namespace, String name);
    K8sIngress createIngress(String namespace, CreateIngressCommand command);
    boolean deleteIngress(String namespace, String name);
}
