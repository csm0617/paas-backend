package com.csm.paas.application.service;

import com.csm.paas.domain.application.ProbeSpec;
import java.util.Map;
import java.util.List;

public record DeployCommand(
        String name,
        String namespace,
        String image,
        int port, // Keep legacy field for backwards compatibility with old frontend clients
        List<PortSpec> ports,
        int replicas,
        int maxReplicas,
        Map<String, String> env,
        Map<String, String> configs,
        Map<String, String> secrets,
        List<com.csm.paas.domain.application.ConfigMount> configMounts,
        List<com.csm.paas.domain.application.SecretMount> secretMounts,
        ProbeSpec livenessProbe,
        ProbeSpec readinessProbe,
        String requestsCpu,
        String requestsMemory,
        String limitsCpu,
        String limitsMemory,
        Map<String, String> nodeSelector,
        String affinityJson,
        String tolerationsJson,
        Integer targetCpuUtilization,
        Integer targetMemoryUtilization,
        Boolean enableService,
        String serviceType,
        Boolean enableIngress,
        String ingressDomain
) {
    public record PortSpec(int port, String protocol, Boolean enableNodePort, Integer nodePort) {}
}
