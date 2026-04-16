package com.csm.paas.domain.pod;

import java.util.List;
import java.util.Map;

public class K8sPod {
    private String name;
    private String namespace;
    private String status;
    private String podIP;
    private String nodeName;
    private String creationTimestamp;
    private Map<String, String> labels;

    private String phase;
    private String reason;
    private String message;
    private List<Container> containers;

    public K8sPod() {}

    public K8sPod(String name, String namespace, String status, String podIP, String nodeName, String creationTimestamp, Map<String, String> labels) {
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

    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<Container> getContainers() { return containers; }
    public void setContainers(List<Container> containers) { this.containers = containers; }

    public static class Container {
        private String name;
        private Boolean ready;
        private Integer restartCount;
        private String state;
        private String reason;
        private String message;

        public Container() {}

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public Boolean getReady() { return ready; }
        public void setReady(Boolean ready) { this.ready = ready; }

        public Integer getRestartCount() { return restartCount; }
        public void setRestartCount(Integer restartCount) { this.restartCount = restartCount; }

        public String getState() { return state; }
        public void setState(String state) { this.state = state; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
