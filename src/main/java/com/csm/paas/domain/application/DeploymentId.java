package com.csm.paas.domain.application;

import java.util.UUID;

public record DeploymentId(String value) {
    public DeploymentId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("DeploymentId value cannot be null or blank");
        }
    }

    public static DeploymentId generate() {
        return new DeploymentId(UUID.randomUUID().toString());
    }
}
