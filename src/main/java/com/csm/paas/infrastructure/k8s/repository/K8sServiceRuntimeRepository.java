package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.service.ServicePort;
import com.csm.paas.domain.service.ServiceRuntimeRepository;
import com.csm.paas.domain.service.ServiceStatus;
import io.fabric8.kubernetes.api.model.*;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

@Repository
public class K8sServiceRuntimeRepository implements ServiceRuntimeRepository {

    private static final String LABEL_SERVICE = "paas.csm.com/service";

    private final KubernetesClient kubernetesClient;

    public K8sServiceRuntimeRepository(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @Override
    public void deploy(String namespace, String serviceName, String image, int replicas,
                       String requestsCpu, String requestsMemory, String limitsCpu, String limitsMemory,
                       List<ServicePort> ports, Map<String, String> env) {
        Map<String, String> labels = Map.of(
                LABEL_SERVICE, serviceName,
                "app.kubernetes.io/name", serviceName
        );

        List<ContainerPort> containerPorts = ports.stream()
                .map(p -> new ContainerPortBuilder()
                        .withContainerPort(p.port())
                        .withProtocol(p.protocol())
                        .build())
                .toList();

        Map<String, Quantity> requests = new HashMap<>();
        if (requestsCpu != null) requests.put("cpu", new Quantity(requestsCpu));
        if (requestsMemory != null) requests.put("memory", new Quantity(requestsMemory));

        Map<String, Quantity> limits = new HashMap<>();
        if (limitsCpu != null) limits.put("cpu", new Quantity(limitsCpu));
        if (limitsMemory != null) limits.put("memory", new Quantity(limitsMemory));

        EnvVar[] envVars = env != null ? env.entrySet().stream()
                .map(e -> new EnvVar(e.getKey(), e.getValue(), null))
                .toArray(EnvVar[]::new) : new EnvVar[0];

        Deployment deployment = new DeploymentBuilder()
                .withNewMetadata()
                .withName(serviceName)
                .withNamespace(namespace)
                .withLabels(labels)
                .endMetadata()
                .withNewSpec()
                .withReplicas(replicas)
                .withNewSelector()
                .withMatchLabels(labels)
                .endSelector()
                .withNewTemplate()
                .withNewMetadata()
                .withLabels(labels)
                .endMetadata()
                .withNewSpec()
                .addNewContainer()
                .withName(serviceName)
                .withImage(image)
                .withImagePullPolicy("IfNotPresent")
                .withPorts(containerPorts)
                .withEnv(envVars)
                .withNewResources()
                .withRequests(requests)
                .withLimits(limits)
                .endResources()
                .endContainer()
                .endSpec()
                .endTemplate()
                .endSpec()
                .build();

        kubernetesClient.apps().deployments().inNamespace(namespace).resource(deployment).serverSideApply();
    }

    @Override
    public void scale(String namespace, String serviceName, int replicas) {
        kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .scale(replicas);
    }

    @Override
    public void updateImage(String namespace, String serviceName, String image) {
        kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .rolling()
                .updateImage(Map.of(serviceName, image));
    }

    @Override
    public void restart(String namespace, String serviceName) {
        kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .rolling()
                .restart();
    }

    @Override
    public void rollback(String namespace, String serviceName) {
        kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .rolling()
                .undo();
    }

    @Override
    public void delete(String namespace, String serviceName) {
        kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .delete();
    }

    @Override
    public int getReadyReplicas(String namespace, String serviceName) {
        Deployment d = kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .get();
        if (d == null || d.getStatus() == null) return 0;
        Integer ready = d.getStatus().getReadyReplicas();
        return ready != null ? ready : 0;
    }

    @Override
    public int getTotalReplicas(String namespace, String serviceName) {
        Deployment d = kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .get();
        if (d == null) return 0;
        Integer replicas = d.getSpec() != null ? d.getSpec().getReplicas() : 0;
        return replicas != null ? replicas : 0;
    }

    @Override
    public ServiceStatus computeStatus(String namespace, String serviceName) {
        Deployment d = kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(serviceName)
                .get();
        if (d == null) return ServiceStatus.UNKNOWN;
        if (d.getStatus() == null) return ServiceStatus.PENDING;

        int desired = d.getSpec() != null && d.getSpec().getReplicas() != null ? d.getSpec().getReplicas() : 1;
        int ready = d.getStatus().getReadyReplicas() != null ? d.getStatus().getReadyReplicas() : 0;
        int available = d.getStatus().getAvailableReplicas() != null ? d.getStatus().getAvailableReplicas() : 0;

        if (desired == 0) return ServiceStatus.STOPPED;
        if (ready >= desired && available >= desired) return ServiceStatus.RUNNING;
        if (ready > 0) return ServiceStatus.DEGRADED;
        return ServiceStatus.UNHEALTHY;
    }

    @Override
    public List<Pod> getPods(String namespace, String serviceName) {
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .withLabel(LABEL_SERVICE, serviceName)
                .list()
                .getItems();
    }
}
