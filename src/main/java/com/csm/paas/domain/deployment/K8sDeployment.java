package com.csm.paas.domain.deployment;

public class K8sDeployment {
    private String name;
    private String namespace;
    private int replicas;
    private int readyReplicas;
    private String image;
    private String creationTimestamp;
    private String status;

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public int getReplicas() { return replicas; }
    public void setReplicas(int replicas) { this.replicas = replicas; }

    public int getReadyReplicas() { return readyReplicas; }
    public void setReadyReplicas(int readyReplicas) { this.readyReplicas = readyReplicas; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public String getCreationTimestamp() { return creationTimestamp; }
    public void setCreationTimestamp(String creationTimestamp) { this.creationTimestamp = creationTimestamp; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
