package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.network.IngressSpec;
import com.csm.paas.domain.network.K8sIngress;
import com.csm.paas.domain.network.K8sService;
import com.csm.paas.domain.network.NetworkRepository;
import com.csm.paas.domain.network.ServiceSpec;
import io.fabric8.kubernetes.api.model.IntOrString;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.api.model.ServicePortBuilder;
import io.fabric8.kubernetes.api.model.StatusDetails;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.networking.v1.IngressBuilder;
import io.fabric8.kubernetes.api.model.networking.v1.IngressRule;
import io.fabric8.kubernetes.api.model.networking.v1.IngressRuleBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class K8sNetworkRepositoryImpl implements NetworkRepository {

    private static final Logger log = LoggerFactory.getLogger(K8sNetworkRepositoryImpl.class);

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
    public K8sService createService(String namespace, ServiceSpec spec) {
        List<io.fabric8.kubernetes.api.model.ServicePort> k8sPorts = new ArrayList<>();
        if (spec.ports() != null) {
            for (K8sService.ServicePort sp : spec.ports()) {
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
                    .withName(spec.name())
                    .withNamespace(namespace)
                .endMetadata()
                .withNewSpec()
                    .withType(spec.type() != null ? spec.type() : "ClusterIP")
                    .withSelector(spec.selector())
                    .addAllToPorts(k8sPorts)
                .endSpec()
                .build();

        Service createdService = kubernetesClient.services().inNamespace(namespace).resource(service).create();
        log.info("创建 K8s Service: {}/{}", namespace, spec.name());
        return mapToDomainService(createdService);
    }

    @Override
    public boolean deleteService(String namespace, String name) {
        log.warn("删除 K8s Service: {}/{}", namespace, name);
        List<StatusDetails> statuses = kubernetesClient.services().inNamespace(namespace).withName(name).delete();
        return statuses != null && !statuses.isEmpty();
    }

    @Override
    public boolean isNodePortAvailable(String namespace, int nodePort) {
        List<Service> services = kubernetesClient.services()
                .inNamespace(namespace)
                .list()
                .getItems();

        for (Service svc : services) {
            if (svc.getSpec() != null && "NodePort".equals(svc.getSpec().getType()) && svc.getSpec().getPorts() != null) {
                for (io.fabric8.kubernetes.api.model.ServicePort port : svc.getSpec().getPorts()) {
                    if (port.getNodePort() != null && port.getNodePort() == nodePort) {
                        return false;
                    }
                }
            }
        }
        return true;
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
    public K8sIngress createIngress(String namespace, IngressSpec spec) {
        List<IngressRule> ingressRules = new ArrayList<>();
        if (spec.rules() != null) {
            for (IngressSpec.IngressRuleSpec ruleSpec : spec.rules()) {
                IngressRule rule = new IngressRuleBuilder()
                        .withHost(ruleSpec.host())
                        .withNewHttp()
                            .addNewPath()
                                .withPath(ruleSpec.path())
                                .withPathType(ruleSpec.pathType() != null ? ruleSpec.pathType() : "Prefix")
                                .withNewBackend()
                                    .withNewService()
                                        .withName(ruleSpec.serviceName())
                                        .withNewPort()
                                            .withNumber(ruleSpec.servicePort())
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
                    .withName(spec.name())
                    .withNamespace(namespace)
                .endMetadata()
                .withNewSpec()
                    .addAllToRules(ingressRules)
                .endSpec()
                .build();

        Ingress createdIngress = kubernetesClient.network().v1().ingresses().inNamespace(namespace).resource(ingress).create();
        log.info("创建 K8s Ingress: {}/{}", namespace, spec.name());
        return mapToDomainIngress(createdIngress);
    }

    @Override
    public boolean deleteIngress(String namespace, String name) {
        log.warn("删除 K8s Ingress: {}/{}", namespace, name);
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
                    for (io.fabric8.kubernetes.api.model.networking.v1.HTTPIngressPath path : rule.getHttp().getPaths()) {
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
            for (io.fabric8.kubernetes.api.model.networking.v1.IngressLoadBalancerIngress lb : k8sIngress.getStatus().getLoadBalancer().getIngress()) {
                if (lb.getIp() != null) {
                    lbIps.add(lb.getIp());
                }
            }
        }
        ingress.setLoadBalancerIPs(lbIps);

        return ingress;
    }
}
