package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.pod.K8sPod;

import java.util.List;
import java.util.Map;

public record PodResponse(
        String name,
        String namespace,
        String status,
        String podIP,
        String nodeName,
        String creationTimestamp,
        Map<String, String> labels,
        String phase,
        String reason,
        String message,
        List<ContainerSummary> containers
) {
    public static PodResponse from(K8sPod pod) {
        return new PodResponse(
                pod.getName(),
                pod.getNamespace(),
                pod.getStatus(),
                pod.getPodIP(),
                pod.getNodeName(),
                pod.getCreationTimestamp(),
                pod.getLabels(),
                pod.getPhase(),
                pod.getReason(),
                pod.getMessage(),
                pod.getContainers() != null ? pod.getContainers().stream().map(ContainerSummary::from).collect(java.util.stream.Collectors.toList()) : List.of()
        );
    }

    public record ContainerSummary(
            String name,
            Boolean ready,
            Integer restartCount,
            String state
    ) {
        public static ContainerSummary from(K8sPod.Container c) {
            return new ContainerSummary(c.getName(), c.getReady(), c.getRestartCount(), c.getState());
        }
    }
}
