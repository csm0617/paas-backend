package com.csm.paas.domain.application;

import java.util.Map;

public class ApplicationDeployment {

    private final DeploymentId id;
    private final String name;
    private final String namespace;
    private ContainerSpec container;
    private ScalingPolicy scaling;
    private ConfigSpec config;
    private NetworkSpec network;
    private SchedulingSpec scheduling;
    private DeploymentStatus status;

    private ApplicationDeployment(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network, SchedulingSpec scheduling, DeploymentStatus status) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Application name cannot be null or empty");
        }
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("Namespace cannot be null or empty");
        }
        if (container == null) {
            throw new IllegalArgumentException("Container specification cannot be null");
        }
        if (container.ports() == null || container.ports().isEmpty()) {
            throw new IllegalArgumentException("Container must have at least one port configured");
        }
        this.id = id != null ? id : DeploymentId.generate();
        this.name = name;
        this.namespace = namespace;
        this.container = container;
        this.scaling = scaling;
        this.config = config != null ? config : new ConfigSpec(null, null, null, null);
        this.network = network != null ? network : new NetworkSpec(false, "ClusterIP", false, null);
        this.scheduling = scheduling != null ? scheduling : new SchedulingSpec(Map.of(), null, null);
        this.status = status != null ? status : DeploymentStatus.PENDING;
    }

    public static ApplicationDeployment create(String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network, SchedulingSpec scheduling) {
        return new ApplicationDeployment(DeploymentId.generate(), name, namespace, container, scaling, config, network, scheduling, DeploymentStatus.PENDING);
    }

    public static ApplicationDeployment create(String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network) {
        return create(name, namespace, container, scaling, config, network, new SchedulingSpec(Map.of(), null, null));
    }
    
    public static ApplicationDeployment create(String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config) {
        return create(name, namespace, container, scaling, config, new NetworkSpec(false, "ClusterIP", false, null));
    }

    public static ApplicationDeployment create(String name, String namespace, ContainerSpec container, ScalingPolicy scaling) {
        return create(name, namespace, container, scaling, new ConfigSpec(null, null, null, null), new NetworkSpec(false, "ClusterIP", false, null));
    }

    public static ApplicationDeployment restore(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network, SchedulingSpec scheduling, DeploymentStatus status) {
        return new ApplicationDeployment(id, name, namespace, container, scaling, config, network, scheduling, status);
    }

    public static ApplicationDeployment restore(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network, DeploymentStatus status) {
        return restore(id, name, namespace, container, scaling, config, network, new SchedulingSpec(Map.of(), null, null), status);
    }
    
    public static ApplicationDeployment restore(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, DeploymentStatus status) {
        return restore(id, name, namespace, container, scaling, config, new NetworkSpec(false, "ClusterIP", false, null), status);
    }
    
    public static ApplicationDeployment restore(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, DeploymentStatus status) {
        return restore(id, name, namespace, container, scaling, new ConfigSpec(null, null, null, null), new NetworkSpec(false, "ClusterIP", false, null), status);
    }

    public void scaleTo(int replicas) {
        this.scaling = new ScalingPolicy(replicas, Math.max(this.scaling.maxReplicas(), replicas), this.scaling.targetCpuUtilization(), this.scaling.targetMemoryUtilization());
    }

    public void updateImage(String newImage) {
        this.container = new ContainerSpec(
                newImage,
                this.container.ports(),
                this.container.envVars(),
                this.container.livenessProbe(),
                this.container.readinessProbe(),
                this.container.resources()
        );
    }

    public void markAsDeployed() {
        this.status = DeploymentStatus.RUNNING;
    }

    public void markAsFailed() {
        this.status = DeploymentStatus.FAILED;
    }

    public DeploymentId id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String namespace() {
        return namespace;
    }

    public ContainerSpec container() {
        return container;
    }

    public ScalingPolicy scaling() {
        return scaling;
    }

    public ConfigSpec config() {
        return config;
    }

    public NetworkSpec network() {
        return network;
    }

    public SchedulingSpec scheduling() {
        return scheduling;
    }

    public void stop() {
        this.scaling = new ScalingPolicy(0, this.scaling.maxReplicas(), this.scaling.targetCpuUtilization(), this.scaling.targetMemoryUtilization());
        this.status = DeploymentStatus.STOPPED;
    }

    public void start() {
        if (this.scaling.minReplicas() == 0) {
            this.scaling = new ScalingPolicy(1, this.scaling.maxReplicas(), this.scaling.targetCpuUtilization(), this.scaling.targetMemoryUtilization());
        }
        this.status = DeploymentStatus.PENDING;
    }

    public DeploymentStatus status() {
        return status;
    }
}
