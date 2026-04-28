package com.csm.paas.domain.application;

import java.util.List;
import java.util.Map;

public record ContainerSpec(
        String name,
        String image,
        String imagePullPolicy,
        List<String> imagePullSecrets,
        List<ContainerPort> ports, 
        Map<String, String> envVars, 
        ProbeSpec livenessProbe, 
        ProbeSpec readinessProbe, 
        ResourcesSpec resources,
        List<ConfigMount> configMounts,
        List<SecretMount> secretMounts,
        Integer replicas,
        ScalingPolicy scaling,
        NetworkSpec network,
        SchedulingSpec scheduling
) {
    public ContainerSpec {
        if (name == null || name.isBlank()) {
            // For backward compatibility
            name = "default-container";
        }
        if (image == null || image.isBlank()) {
            throw new IllegalArgumentException("Container image cannot be null or blank");
        }
        if (ports == null || ports.isEmpty()) {
            throw new IllegalArgumentException("Container ports cannot be empty");
        }
        if (envVars == null) {
            envVars = Map.of();
        }
        if (resources == null) {
            resources = new ResourcesSpec(null, null, null, null);
        }
        if (configMounts == null) {
            configMounts = List.of();
        }
        if (secretMounts == null) {
            secretMounts = List.of();
        }
        if (replicas == null) replicas = 1;
        if (scaling == null) scaling = new ScalingPolicy(replicas, Math.max(replicas, 1), null, null);
        if (network == null) network = new NetworkSpec(false, "ClusterIP", false, null);
        if (scheduling == null) scheduling = new SchedulingSpec(Map.of(), "", "");
    }
    
    // Legacy constructors for backward compatibility
    public ContainerSpec(String image, List<ContainerPort> ports, Map<String, String> envVars, ProbeSpec livenessProbe, ProbeSpec readinessProbe, ResourcesSpec resources) {
        this("default-container", image, null, null, ports, envVars, livenessProbe, readinessProbe, resources, List.of(), List.of(), 1,
             new ScalingPolicy(1, 1, null, null), new NetworkSpec(false, "ClusterIP", false, null), new SchedulingSpec(Map.of(), "", ""));
    }
    
    public ContainerSpec(String image, List<ContainerPort> ports, Map<String, String> envVars) {
        this("default-container", image, null, null, ports, envVars, null, null, new ResourcesSpec(null, null, null, null), List.of(), List.of(), 1,
             new ScalingPolicy(1, 1, null, null), new NetworkSpec(false, "ClusterIP", false, null), new SchedulingSpec(Map.of(), "", ""));
    }

    public ContainerSpec(String image, List<ContainerPort> ports, Map<String, String> envVars, ProbeSpec livenessProbe, ProbeSpec readinessProbe) {
        this("default-container", image, null, null, ports, envVars, livenessProbe, readinessProbe, new ResourcesSpec(null, null, null, null), List.of(), List.of(), 1,
             new ScalingPolicy(1, 1, null, null), new NetworkSpec(false, "ClusterIP", false, null), new SchedulingSpec(Map.of(), "", ""));
    }
}
