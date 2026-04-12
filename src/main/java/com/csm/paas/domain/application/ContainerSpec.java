package com.csm.paas.domain.application;

import java.util.Map;

public record ContainerSpec(String image, int port, Map<String, String> envVars, ProbeSpec livenessProbe, ProbeSpec readinessProbe) {
    public ContainerSpec {
        if (image == null || image.isBlank()) {
            throw new IllegalArgumentException("Container image cannot be null or blank");
        }
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number");
        }
        if (envVars == null) {
            envVars = Map.of();
        }
    }
    
    // Legacy constructor for backward compatibility
    public ContainerSpec(String image, int port, Map<String, String> envVars) {
        this(image, port, envVars, null, null);
    }
}
