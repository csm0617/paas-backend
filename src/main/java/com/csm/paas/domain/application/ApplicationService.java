package com.csm.paas.domain.application;

import java.util.List;

public record ApplicationService(
        String name,
        String version,
        String description,
        int replicas,
        ScalingPolicy scaling,
        NetworkSpec network,
        List<ContainerSpec> containers,
        SchedulingSpec scheduling,
        ConfigSpec config,
        DeploymentStatus status
) {
    public static ApplicationService create(String name, String version, String description, int replicas, ScalingPolicy scaling, NetworkSpec network, List<ContainerSpec> containers, SchedulingSpec scheduling, ConfigSpec config) {
        return new ApplicationService(name, version, description, replicas, scaling, network, containers, scheduling, config, DeploymentStatus.PENDING);
    }

    public static ApplicationService restore(String name, String version, String description, int replicas, ScalingPolicy scaling, NetworkSpec network, List<ContainerSpec> containers, SchedulingSpec scheduling, ConfigSpec config, DeploymentStatus status) {
        return new ApplicationService(name, version, description, replicas, scaling, network, containers, scheduling, config, status);
    }
}
