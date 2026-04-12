package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.pod.Pod;
import com.csm.paas.domain.pod.PodRepository;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class K8sPodRepository implements PodRepository {

    private final KubernetesClient kubernetesClient;

    public K8sPodRepository(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @Override
    public List<Pod> findByNamespace(String namespace) {
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .list()
                .getItems()
                .stream()
                .map(this::mapToDomainPod)
                .collect(Collectors.toList());
    }

    @Override
    public List<Pod> findByNamespaceAndLabel(String namespace, Map<String, String> labels) {
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .withLabels(labels)
                .list()
                .getItems()
                .stream()
                .map(this::mapToDomainPod)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Pod> findByNameAndNamespace(String name, String namespace) {
        io.fabric8.kubernetes.api.model.Pod k8sPod = kubernetesClient.pods()
                .inNamespace(namespace)
                .withName(name)
                .get();

        if (k8sPod == null) {
            return Optional.empty();
        }

        return Optional.of(mapToDomainPod(k8sPod));
    }

    @Override
    public boolean delete(String name, String namespace) {
        List<io.fabric8.kubernetes.api.model.StatusDetails> statuses = kubernetesClient.pods()
                .inNamespace(namespace)
                .withName(name)
                .delete();
        return statuses != null && !statuses.isEmpty();
    }

    @Override
    public String getLogs(String name, String namespace, int tailLines) {
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .withName(name)
                .tailingLines(tailLines)
                .getLog();
    }

    private Pod mapToDomainPod(io.fabric8.kubernetes.api.model.Pod k8sPod) {
        String status = "Unknown";
        String podIP = null;
        if (k8sPod.getStatus() != null) {
            status = k8sPod.getStatus().getPhase() != null ? k8sPod.getStatus().getPhase() : "Unknown";
            podIP = k8sPod.getStatus().getPodIP();
        }
        
        String nodeName = null;
        if (k8sPod.getSpec() != null) {
            nodeName = k8sPod.getSpec().getNodeName();
        }

        return new Pod(
                k8sPod.getMetadata().getName(),
                k8sPod.getMetadata().getNamespace(),
                status,
                podIP,
                nodeName,
                k8sPod.getMetadata().getCreationTimestamp(),
                k8sPod.getMetadata().getLabels()
        );
    }
}
