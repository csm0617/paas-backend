package com.csm.paas.application.service;

import com.csm.paas.application.dto.CreateIngressCommand;
import com.csm.paas.application.dto.CreateServiceCommand;
import com.csm.paas.domain.network.K8sIngress;
import com.csm.paas.domain.network.K8sService;
import com.csm.paas.domain.network.NetworkRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NetworkAppService {

    private final NetworkRepository networkRepository;

    public NetworkAppService(NetworkRepository networkRepository) {
        this.networkRepository = networkRepository;
    }

    public List<K8sService> listServices(String namespace) {
        return networkRepository.listServices(namespace);
    }

    public K8sService getService(String namespace, String name) {
        return networkRepository.getService(namespace, name)
                .orElseThrow(() -> new RuntimeException("Service not found: " + name + " in namespace " + namespace));
    }

    public K8sService createService(String namespace, CreateServiceCommand command) {
        return networkRepository.createService(namespace, command);
    }

    public void deleteService(String namespace, String name) {
        boolean deleted = networkRepository.deleteService(namespace, name);
        if (!deleted) {
            throw new RuntimeException("Service not found for deletion: " + name + " in namespace " + namespace);
        }
    }

    public List<K8sIngress> listIngresses(String namespace) {
        return networkRepository.listIngresses(namespace);
    }

    public K8sIngress getIngress(String namespace, String name) {
        return networkRepository.getIngress(namespace, name)
                .orElseThrow(() -> new RuntimeException("Ingress not found: " + name + " in namespace " + namespace));
    }

    public K8sIngress createIngress(String namespace, CreateIngressCommand command) {
        return networkRepository.createIngress(namespace, command);
    }

    public void deleteIngress(String namespace, String name) {
        boolean deleted = networkRepository.deleteIngress(namespace, name);
        if (!deleted) {
            throw new RuntimeException("Ingress not found for deletion: " + name + " in namespace " + namespace);
        }
    }
}
