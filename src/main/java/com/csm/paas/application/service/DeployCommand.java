package com.csm.paas.application.service;

import com.csm.paas.domain.application.ConfigMount;
import com.csm.paas.domain.application.ProbeSpec;
import com.csm.paas.domain.application.SecretMount;
import java.util.Map;
import java.util.List;

public record DeployCommand(
        String name,
        String namespace,
        String description,
        List<ServiceCommand> services
) {
    public record ServiceCommand(
            String name,
            String version,
            String description,
            int replicas,
            int maxReplicas,
            Integer targetCpuUtilization,
            Integer targetMemoryUtilization,
            Boolean enableService,
            String serviceType,
            Boolean enableIngress,
            String ingressDomain,
            Map<String, String> configs,
            Map<String, String> secrets,
            Map<String, String> nodeSelector,
            String affinityJson,
            String tolerationsJson,
            List<ContainerCommand> containers
    ) {}

    public record ContainerCommand(
            String name,
            String image,
            String imagePullPolicy,
            List<String> imagePullSecrets,
            List<PortSpec> ports,
            Map<String, String> env,
            ProbeSpec livenessProbe,
            ProbeSpec readinessProbe,
            String requestsCpu,
            String requestsMemory,
            String limitsCpu,
            String limitsMemory,
            List<ConfigMount> configMounts,
            List<SecretMount> secretMounts,
            Integer replicas,
            Integer maxReplicas,
            Integer targetCpuUtilization,
            Integer targetMemoryUtilization,
            Boolean enableService,
            String serviceType,
            Boolean enableIngress,
            String ingressDomain,
            Map<String, String> nodeSelector,
            String affinityJson,
            String tolerationsJson
    ) {}

    public record PortSpec(int port, String protocol, Boolean enableNodePort, Integer nodePort) {}
}
