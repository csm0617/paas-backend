package com.csm.paas.domain.secret;

import java.util.Map;

public class K8sSecret {
    private String name;
    private String namespace;
    private Map<String, String> data;
    private String creationTimestamp;

    public K8sSecret() {}

    public K8sSecret(String name, String namespace, Map<String, String> data, String creationTimestamp) {
        this.name = name;
        this.namespace = namespace;
        this.data = data;
        this.creationTimestamp = creationTimestamp;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }
    public Map<String, String> getData() { return data; }
    public void setData(Map<String, String> data) { this.data = data; }
    public String getCreationTimestamp() { return creationTimestamp; }
    public void setCreationTimestamp(String creationTimestamp) { this.creationTimestamp = creationTimestamp; }
}