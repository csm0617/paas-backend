package com.csm.paas.domain.application;

public class    ApplicationDeployment {

    private final DeploymentId id;
    private final String name;
    private final String namespace;
    private ContainerSpec container;
    private ScalingPolicy scaling;
    private ConfigSpec config;
    private NetworkSpec network;
    private DeploymentStatus status;

    private ApplicationDeployment(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network, DeploymentStatus status) {
        this.id = id;
        this.name = name;
        this.namespace = namespace;
        this.container = container;
        this.scaling = scaling;
        this.config = config != null ? config : new ConfigSpec(null, null);
        this.network = network != null ? network : new NetworkSpec(false, "ClusterIP", false, null);
        this.status = status;
    }

    public static ApplicationDeployment create(String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Deployment name cannot be null or empty");
        }
        if (namespace == null || namespace.trim().isEmpty()) {
            throw new IllegalArgumentException("Namespace cannot be null or empty");
        }
        return new ApplicationDeployment(DeploymentId.generate(), name, namespace, container, scaling, config, network, DeploymentStatus.PENDING);
    }
    
    // Legacy create
    public static ApplicationDeployment create(String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config) {
        return create(name, namespace, container, scaling, config, new NetworkSpec(false, "ClusterIP", false, null));
    }

    // Legacy create without ConfigSpec and NetworkSpec
    public static ApplicationDeployment create(String name, String namespace, ContainerSpec container, ScalingPolicy scaling) {
        return create(name, namespace, container, scaling, new ConfigSpec(null, null), new NetworkSpec(false, "ClusterIP", false, null));
    }

    public static ApplicationDeployment restore(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, NetworkSpec network, DeploymentStatus status) {
        return new ApplicationDeployment(id, name, namespace, container, scaling, config, network, status);
    }
    
    // Legacy restore
    public static ApplicationDeployment restore(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, ConfigSpec config, DeploymentStatus status) {
        return restore(id, name, namespace, container, scaling, config, new NetworkSpec(false, "ClusterIP", false, null), status);
    }
    
    // Legacy restore without ConfigSpec
    public static ApplicationDeployment restore(DeploymentId id, String name, String namespace, ContainerSpec container, ScalingPolicy scaling, DeploymentStatus status) {
        return restore(id, name, namespace, container, scaling, new ConfigSpec(null, null), new NetworkSpec(false, "ClusterIP", false, null), status);
    }

    public void scaleTo(int replicas) {
        this.scaling = new ScalingPolicy(replicas, Math.max(this.scaling.maxReplicas(), replicas), this.scaling.targetCpuUtilization(), this.scaling.targetMemoryUtilization());
    }

    public void updateImage(String newImage) {
        this.container = new ContainerSpec(newImage, this.container.port(), this.container.envVars());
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
