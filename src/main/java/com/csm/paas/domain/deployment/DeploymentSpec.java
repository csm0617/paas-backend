package com.csm.paas.domain.deployment;

import com.csm.paas.domain.application.ConfigMount;
import com.csm.paas.domain.application.ContainerPort;
import com.csm.paas.domain.application.NetworkSpec;
import com.csm.paas.domain.application.ScalingPolicy;
import com.csm.paas.domain.application.SecretMount;

import java.util.List;
import java.util.Map;

public record DeploymentSpec(
        String name,
        String namespace,
        String image,
        List<ContainerPort> ports,
        int replicas,
        String requestsCpu,
        String requestsMemory,
        String limitsCpu,
        String limitsMemory,
        Map<String, String> nodeSelector,
        String affinityJson,
        String tolerationsJson,
        NetworkSpec network,
        ScalingPolicy scaling,
        List<ConfigMount> configMounts,
        List<SecretMount> secretMounts,
        Map<String, String> configs,
        Map<String, String> secrets,
        Map<String, String> labels
) {
    public DeploymentSpec {
        if (ports == null) ports = List.of();
        if (configMounts == null) configMounts = List.of();
        if (secretMounts == null) secretMounts = List.of();
        if (configs == null) configs = Map.of();
        if (secrets == null) secrets = Map.of();
        if (labels == null) labels = Map.of();
    }

    public int primaryPort() {
        return ports.isEmpty() ? 80 : ports.get(0).port();
    }
}
