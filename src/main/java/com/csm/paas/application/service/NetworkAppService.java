package com.csm.paas.application.service;

import com.csm.paas.application.dto.CreateIngressCommand;
import com.csm.paas.application.dto.CreateServiceCommand;
import com.csm.paas.domain.network.IngressNotFoundException;
import com.csm.paas.domain.network.IngressSpec;
import com.csm.paas.domain.network.K8sIngress;
import com.csm.paas.domain.network.K8sService;
import com.csm.paas.domain.network.NetworkRepository;
import com.csm.paas.domain.network.ServiceNotFoundException;
import com.csm.paas.domain.network.ServiceSpec;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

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
        ServiceSpec spec = new ServiceSpec(
                command.getName(),
                command.getType(),
                command.getPorts(),
                command.getSelector()
        );
        return networkRepository.createService(namespace, spec);
    }

    public void deleteService(String namespace, String name) {
        boolean deleted = networkRepository.deleteService(namespace, name);
        if (!deleted) {
            throw new ServiceNotFoundException(name, namespace);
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
        List<IngressSpec.IngressRuleSpec> ruleSpecs = command.getRules() != null
                ? command.getRules().stream()
                    .map(r -> new IngressSpec.IngressRuleSpec(r.getHost(), r.getPath(), r.getPathType(), r.getServiceName(), r.getServicePort()))
                    .collect(Collectors.toList())
                : List.of();
        IngressSpec spec = new IngressSpec(command.getName(), ruleSpecs);
        return networkRepository.createIngress(namespace, spec);
    }

    public void deleteIngress(String namespace, String name) {
        boolean deleted = networkRepository.deleteIngress(namespace, name);
        if (!deleted) {
            throw new IngressNotFoundException(name, namespace);
        }
    }

    public boolean isNodePortAvailable(String namespace, int nodePort) {
        return networkRepository.isNodePortAvailable(namespace, nodePort);
    }
}
