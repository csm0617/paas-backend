package com.csm.paas.domain.pod;

import java.util.Map;

public class Pod {
    private String name;
    private String namespace;
    private String status;
    private String podIP;
    private String nodeName;
    private String creationTimestamp;
    private Map<String, String> labels;

    public Pod() {}

    public Pod(String name, String namespace, String status, String podIP, String nodeName, String creationTimestamp, Map<String, String> labels) {
        this.name = name;
        this.namespace = namespace;
        this.status = status;
        this.podIP = podIP;
        this.nodeName = nodeName;
        this.creationTimestamp = creationTimestamp;
        this.labels = labels;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPodIP() { return podIP; }
    public void setPodIP(String podIP) { this.podIP = podIP; }

    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }

    public String getCreationTimestamp() { return creationTimestamp; }
    public void setCreationTimestamp(String creationTimestamp) { this.creationTimestamp = creationTimestamp; }

    public Map<String, String> getLabels() { return labels; }
    public void setLabels(Map<String, String> labels) { this.labels = labels; }
}
