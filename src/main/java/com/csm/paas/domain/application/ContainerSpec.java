package com.csm.paas.domain.application;

import java.util.List;
import java.util.Map;

public record ContainerSpec(String image, List<ContainerPort> ports, Map<String, String> envVars, ProbeSpec livenessProbe, ProbeSpec readinessProbe, ResourcesSpec resources) {
    public ContainerSpec {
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
    }
    
    public ContainerSpec(String image, List<ContainerPort> ports, Map<String, String> envVars) {
        this(image, ports, envVars, null, null, new ResourcesSpec(null, null, null, null));
    }

    public ContainerSpec(String image, List<ContainerPort> ports, Map<String, String> envVars, ProbeSpec livenessProbe, ProbeSpec readinessProbe) {
        this(image, ports, envVars, livenessProbe, readinessProbe, new ResourcesSpec(null, null, null, null));
    }
}
