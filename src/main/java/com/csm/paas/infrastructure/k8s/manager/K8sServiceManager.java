package com.csm.paas.infrastructure.k8s.manager;

import com.csm.paas.domain.application.ContainerPort;
import com.csm.paas.domain.application.NetworkSpec;
import io.fabric8.kubernetes.api.model.IntOrString;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.api.model.ServicePort;
import io.fabric8.kubernetes.api.model.ServicePortBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class K8sServiceManager {

    private static final Logger log = LoggerFactory.getLogger(K8sServiceManager.class);

    private final KubernetesClient client;

    public K8sServiceManager(KubernetesClient client) {
        this.client = client;
    }

    public void createOrUpdateServices(String namespace, String releaseName,
                                       Map<String, String> labels, Map<String, String> selector,
                                       NetworkSpec network, List<ContainerPort> allPorts) {
        if (network == null || !Boolean.TRUE.equals(network.enableService())) {
            deleteServices(namespace, releaseName);
            return;
        }

        boolean legacyNodePort = "NodePort".equals(network.serviceType())
                && allPorts.stream().noneMatch(p -> Boolean.TRUE.equals(p.enableNodePort()));

        List<ContainerPort> nodePorts = allPorts.stream()
                .filter(p -> Boolean.TRUE.equals(p.enableNodePort()) || legacyNodePort)
                .collect(Collectors.toList());

        List<ContainerPort> clusterIpPorts = allPorts.stream()
                .filter(p -> !nodePorts.contains(p))
                .collect(Collectors.toList());

        if (!nodePorts.isEmpty()) {
            String svcName = clusterIpPorts.isEmpty() ? releaseName : releaseName + "-ext";
            List<ServicePort> sps = buildServicePorts(nodePorts);
            Service svc = new ServiceBuilder()
                    .withNewMetadata()
                    .withName(svcName)
                    .withNamespace(namespace)
                    .withLabels(labels)
                    .endMetadata()
                    .withNewSpec()
                    .withType("NodePort")
                    .withSelector(selector)
                    .withPorts(sps)
                    .endSpec()
                    .build();
            client.services().inNamespace(namespace).resource(svc).serverSideApply();
            log.info("创建 K8s Service: {}/{}", namespace, svcName);
        } else {
            client.services().inNamespace(namespace).withName(releaseName + "-ext").delete();
        }

        if (!clusterIpPorts.isEmpty()) {
            String svcName = releaseName;
            List<ServicePort> sps = buildClusterIpPorts(clusterIpPorts);
            Service svc = new ServiceBuilder()
                    .withNewMetadata()
                    .withName(svcName)
                    .withNamespace(namespace)
                    .withLabels(labels)
                    .endMetadata()
                    .withNewSpec()
                    .withType("ClusterIP")
                    .withSelector(selector)
                    .withPorts(sps)
                    .endSpec()
                    .build();
            client.services().inNamespace(namespace).resource(svc).serverSideApply();
            log.info("创建 K8s Service: {}/{}", namespace, svcName);
        } else if (!nodePorts.isEmpty()) {
            client.services().inNamespace(namespace).withName(releaseName + "-ext").delete();
        } else {
            client.services().inNamespace(namespace).withName(releaseName).delete();
            client.services().inNamespace(namespace).withName(releaseName + "-ext").delete();
        }
    }

    public void deleteServices(String namespace, String releaseName) {
        log.warn("删除 K8s Service: {}/{}", namespace, releaseName);
        client.services().inNamespace(namespace).withName(releaseName).delete();
        client.services().inNamespace(namespace).withName(releaseName + "-ext").delete();
    }

    private List<ServicePort> buildServicePorts(List<ContainerPort> ports) {
        return ports.stream()
                .map(p -> {
                    ServicePortBuilder builder = new ServicePortBuilder()
                            .withName(p.protocol().toLowerCase() + "-" + p.port())
                            .withPort(p.port())
                            .withTargetPort(new IntOrString(p.port()))
                            .withProtocol(p.protocol());
                    if (p.nodePort() != null) {
                        builder.withNodePort(p.nodePort());
                    }
                    return builder.build();
                })
                .collect(Collectors.toList());
    }

    private List<ServicePort> buildClusterIpPorts(List<ContainerPort> ports) {
        return ports.stream()
                .map(p -> new ServicePortBuilder()
                        .withName(p.protocol().toLowerCase() + "-" + p.port())
                        .withPort(p.port())
                        .withTargetPort(new IntOrString(p.port()))
                        .withProtocol(p.protocol())
                        .build())
                .collect(Collectors.toList());
    }
}
