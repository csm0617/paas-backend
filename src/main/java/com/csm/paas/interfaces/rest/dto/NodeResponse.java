package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.node.K8sNode;
import com.csm.paas.domain.node.K8sTaint;

import java.util.List;
import java.util.Map;

public record NodeResponse(
        String name,
        String status,
        List<String> roles,
        String kubeletVersion,
        String osImage,
        String internalIp,
        String externalIp,
        String cpuCapacity,
        String memoryCapacity,
        String podCapacity,
        String cpuAllocatable,
        String memoryAllocatable,
        String podAllocatable,
        Map<String, String> labels,
        List<TaintSummary> taints,
        boolean unschedulable
) {
    public static NodeResponse from(K8sNode node) {
        return new NodeResponse(
                node.getName(),
                node.getStatus(),
                node.getRoles(),
                node.getKubeletVersion(),
                node.getOsImage(),
                node.getInternalIp(),
                node.getExternalIp(),
                node.getCpuCapacity(),
                node.getMemoryCapacity(),
                node.getPodCapacity(),
                node.getCpuAllocatable(),
                node.getMemoryAllocatable(),
                node.getPodAllocatable(),
                node.getLabels(),
                node.getTaints() != null ? node.getTaints().stream().map(TaintSummary::from).collect(java.util.stream.Collectors.toList()) : List.of(),
                node.isUnschedulable()
        );
    }

    public record TaintSummary(
            String key,
            String value,
            String effect
    ) {
        public static TaintSummary from(K8sTaint taint) {
            return new TaintSummary(taint.getKey(), taint.getValue(), taint.getEffect());
        }
    }
}
