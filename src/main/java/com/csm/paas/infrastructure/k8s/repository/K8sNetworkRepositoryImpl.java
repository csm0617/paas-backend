package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.application.dto.CreateIngressCommand;
import com.csm.paas.application.dto.CreateServiceCommand;
import com.csm.paas.domain.network.K8sIngress;
import com.csm.paas.domain.network.K8sService;
import com.csm.paas.domain.network.NetworkRepository;
import io.fabric8.kubernetes.api.model.*;
import io.fabric8.kubernetes.api.model.networking.v1.*;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class K8sNetworkRepositoryImpl implements NetworkRepository {

    private final KubernetesClient kubernetesClient;

    public K8sNetworkRepositoryImpl(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @Override
    public List<K8sService> listServices(String namespace) {
        return kubernetesClient.services().inNamespace(namespace).list().getItems().stream()
                .map(this::mapToDomainService)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<K8sService> getService(String namespace, String name) {
        Service k8sSvc = kubernetesClient.services().inNamespace(namespace).withName(name).get();
        if (k8sSvc == null) {
            return Optional.empty();
        }
        return Optional.of(mapToDomainService(k8sSvc));
    }

    @Override
    public K8sService createService(String namespace, CreateServiceCommand command) {
        List<ServicePort> k8sPorts = new ArrayList<>();
        if (command.getPorts() != null) {
            for (K8sService.ServicePort sp : command.getPorts()) {
                ServicePortBuilder builder = new ServicePortBuilder()
                        .withName(sp.getName())
                        .withPort(sp.getPort())
                        .withProtocol(sp.getProtocol() != null ? sp.getProtocol() : "TCP");
                if (sp.getTargetPort() != null) {
                    builder.withTargetPort(new IntOrString(sp.getTargetPort()));
                }
                if (sp.getNodePort() != null) {
                    builder.withNodePort(sp.getNodePort());
                }
                k8sPorts.add(builder.build());
            }
        }

        Service service = new ServiceBuilder()
                .withNewMetadata()
                    .withName(command.getName())
                    .withNamespace(namespace)
                .endMetadata()
                .withNewSpec()
                    .withType(command.getType() != null ? command.getType() : "ClusterIP")
                    .withSelector(command.getSelector())
                    .addAllToPorts(k8sPorts)
                .endSpec()
                .build();

        Service createdService = kubernetesClient.services().inNamespace(namespace).resource(service).create();
        return mapToDomainService(createdService);
    }

    @Override
    public boolean deleteService(String namespace, String name) {
        List<StatusDetails> statuses = kubernetesClient.services().inNamespace(namespace).withName(name).delete();
        return statuses != null && !statuses.isEmpty();
    }

    @Override
    public List<K8sIngress> listIngresses(String namespace) {
        return kubernetesClient.network().v1().ingresses().inNamespace(namespace).list().getItems().stream()
                .map(this::mapToDomainIngress)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<K8sIngress> getIngress(String namespace, String name) {
        Ingress k8sIngress = kubernetesClient.network().v1().ingresses().inNamespace(namespace).withName(name).get();
        if (k8sIngress == null) {
            return Optional.empty();
        }
        return Optional.of(mapToDomainIngress(k8sIngress));
    }

    @Override
    public K8sIngress createIngress(String namespace, CreateIngressCommand command) {
        List<IngressRule> ingressRules = new ArrayList<>();
        if (command.getRules() != null) {
            for (CreateIngressCommand.IngressRuleDto ruleDto : command.getRules()) {
                IngressRule rule = new IngressRuleBuilder()
                        .withHost(ruleDto.getHost())
                        .withNewHttp()
                            .addNewPath()
                                .withPath(ruleDto.getPath())
                                .withPathType(ruleDto.getPathType() != null ? ruleDto.getPathType() : "Prefix")
                                .withNewBackend()
                                    .withNewService()
                                        .withName(ruleDto.getServiceName())
                                        .withNewPort()
                                            .withNumber(ruleDto.getServicePort())
                                        .endPort()
                                    .endService()
                                .endBackend()
                            .endPath()
                        .endHttp()
                        .build();
                ingressRules.add(rule);
            }
        }

        Ingress ingress = new IngressBuilder()
                .withNewMetadata()
                    .withName(command.getName())
                    .withNamespace(namespace)
                .endMetadata()
                .withNewSpec()
                    .addAllToRules(ingressRules)
                .endSpec()
                .build();

        Ingress createdIngress = kubernetesClient.network().v1().ingresses().inNamespace(namespace).resource(ingress).create();
        return mapToDomainIngress(createdIngress);
    }

    @Override
    public boolean deleteIngress(String namespace, String name) {
        List<StatusDetails> statuses = kubernetesClient.network().v1().ingresses().inNamespace(namespace).withName(name).delete();
        return statuses != null && !statuses.isEmpty();
    }

    private K8sService mapToDomainService(Service k8sSvc) {
        K8sService svc = new K8sService();
        if (k8sSvc.getMetadata() != null) {
            svc.setName(k8sSvc.getMetadata().getName());
            svc.setNamespace(k8sSvc.getMetadata().getNamespace());
        }
        if (k8sSvc.getSpec() != null) {
            svc.setType(k8sSvc.getSpec().getType());
            svc.setClusterIP(k8sSvc.getSpec().getClusterIP());
            svc.setExternalIPs(k8sSvc.getSpec().getExternalIPs());
            svc.setSelector(k8sSvc.getSpec().getSelector());

            if (k8sSvc.getSpec().getPorts() != null) {
                List<K8sService.ServicePort> ports = k8sSvc.getSpec().getPorts().stream().map(p -> {
                    K8sService.ServicePort sp = new K8sService.ServicePort();
                    sp.setName(p.getName());
                    sp.setPort(p.getPort());
                    if (p.getTargetPort() != null) {
                        sp.setTargetPort(p.getTargetPort().getIntVal());
                    }
                    sp.setNodePort(p.getNodePort());
                    sp.setProtocol(p.getProtocol());
                    return sp;
                }).collect(Collectors.toList());
                svc.setPorts(ports);
            } else {
                svc.setPorts(Collections.emptyList());
            }
        }
        return svc;
    }

    private K8sIngress mapToDomainIngress(Ingress k8sIngress) {
        K8sIngress ingress = new K8sIngress();
        if (k8sIngress.getMetadata() != null) {
            ingress.setName(k8sIngress.getMetadata().getName());
            ingress.setNamespace(k8sIngress.getMetadata().getNamespace());
        }
        
        List<String> hosts = new ArrayList<>();
        List<String> paths = new ArrayList<>();
        List<String> lbIps = new ArrayList<>();

        if (k8sIngress.getSpec() != null && k8sIngress.getSpec().getRules() != null) {
            for (IngressRule rule : k8sIngress.getSpec().getRules()) {
                if (rule.getHost() != null) {
                    hosts.add(rule.getHost());
                }
                if (rule.getHttp() != null && rule.getHttp().getPaths() != null) {
                    for (HTTPIngressPath path : rule.getHttp().getPaths()) {
                        if (path.getPath() != null) {
                            paths.add(path.getPath());
                        }
                    }
                }
            }
        }
        ingress.setHosts(hosts);
        ingress.setPaths(paths);

        if (k8sIngress.getStatus() != null && k8sIngress.getStatus().getLoadBalancer() != null 
                && k8sIngress.getStatus().getLoadBalancer().getIngress() != null) {
            for (IngressLoadBalancerIngress lb : k8sIngress.getStatus().getLoadBalancer().getIngress()) {
                if (lb.getIp() != null) {
                    lbIps.add(lb.getIp());
                }
            }
        }
        ingress.setLoadBalancerIPs(lbIps);

        return ingress;
    }
}
