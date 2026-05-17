package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.pod.K8sPod;
import com.csm.paas.domain.pod.PodRepository;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class K8sPodRepository implements PodRepository {

    private static final Logger log = LoggerFactory.getLogger(K8sPodRepository.class);

    private final KubernetesClient kubernetesClient;

    public K8sPodRepository(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @Override
    public List<K8sPod> findByNamespace(String namespace) {
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .list()
                .getItems()
                .stream()
                .map(this::mapToDomainPod)
                .collect(Collectors.toList());
    }

    @Override
    public List<K8sPod> findByNamespaceAndLabel(String namespace, Map<String, String> labels) {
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
    public Optional<K8sPod> findByNameAndNamespace(String name, String namespace) {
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
        log.warn("删除 K8s Pod: {}/{}", namespace, name);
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

    private K8sPod mapToDomainPod(io.fabric8.kubernetes.api.model.Pod k8sPod) {
        String phase = "Unknown";
        String podIP = null;
        List<io.fabric8.kubernetes.api.model.ContainerStatus> containerStatuses = Collections.emptyList();
        if (k8sPod.getStatus() != null) {
            phase = k8sPod.getStatus().getPhase() != null ? k8sPod.getStatus().getPhase() : "Unknown";
            podIP = k8sPod.getStatus().getPodIP();
            containerStatuses = k8sPod.getStatus().getContainerStatuses() != null
                    ? k8sPod.getStatus().getContainerStatuses()
                    : Collections.emptyList();
        }

        String nodeName = null;
        if (k8sPod.getSpec() != null) {
            nodeName = k8sPod.getSpec().getNodeName();
        }

        K8sPod domainPod = new K8sPod(
                k8sPod.getMetadata().getName(),
                k8sPod.getMetadata().getNamespace(),
                phase,
                podIP,
                nodeName,
                k8sPod.getMetadata().getCreationTimestamp(),
                k8sPod.getMetadata().getLabels()
        );
        domainPod.setPhase(phase);

        List<K8sPod.Container> containers = new ArrayList<>();
        String preferredReason = null;
        String preferredMessage = null;
        boolean hasWaiting = false;
        boolean hasTerminated = false;

        for (io.fabric8.kubernetes.api.model.ContainerStatus cs : containerStatuses) {
            K8sPod.Container c = new K8sPod.Container();
            c.setName(cs.getName());
            c.setReady(cs.getReady());
            c.setRestartCount(cs.getRestartCount());

            String state = null;
            String reason = null;
            String message = null;

            if (cs.getState() != null) {
                if (cs.getState().getWaiting() != null) {
                    state = "waiting";
                    reason = cs.getState().getWaiting().getReason();
                    message = cs.getState().getWaiting().getMessage();
                    if (!hasWaiting && (reason != null || message != null)) {
                        preferredReason = reason;
                        preferredMessage = message;
                        hasWaiting = true;
                    }
                } else if (cs.getState().getTerminated() != null) {
                    state = "terminated";
                    reason = cs.getState().getTerminated().getReason();
                    message = cs.getState().getTerminated().getMessage();
                    if (!hasWaiting && !hasTerminated && (reason != null || message != null)) {
                        preferredReason = reason;
                        preferredMessage = message;
                        hasTerminated = true;
                    }
                } else if (cs.getState().getRunning() != null) {
                    state = "running";
                }
            }

            c.setState(state);
            c.setReason(reason);
            c.setMessage(message);
            containers.add(c);
        }

        domainPod.setContainers(containers);
        domainPod.setReason(preferredReason);
        domainPod.setMessage(preferredMessage);

        return domainPod;
    }
}
