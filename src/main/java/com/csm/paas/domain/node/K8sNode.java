package com.csm.paas.domain.node;

import java.util.List;
import java.util.Map;

public class K8sNode {
    private String name;
    private String status;
    private List<String> roles;
    private String kubeletVersion;
    private String osImage;
    private String internalIp;
    private String externalIp;
    private String cpuCapacity;
    private String memoryCapacity;
    private String podCapacity;
    private String cpuAllocatable;
    private String memoryAllocatable;
    private String podAllocatable;
    private Map<String, String> labels;
    private List<K8sTaint> taints;
    private boolean unschedulable;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public String getKubeletVersion() {
        return kubeletVersion;
    }

    public void setKubeletVersion(String kubeletVersion) {
        this.kubeletVersion = kubeletVersion;
    }

    public String getOsImage() {
        return osImage;
    }

    public void setOsImage(String osImage) {
        this.osImage = osImage;
    }

    public String getInternalIp() {
        return internalIp;
    }

    public void setInternalIp(String internalIp) {
        this.internalIp = internalIp;
    }

    public String getExternalIp() {
        return externalIp;
    }

    public void setExternalIp(String externalIp) {
        this.externalIp = externalIp;
    }

    public String getCpuCapacity() {
        return cpuCapacity;
    }

    public void setCpuCapacity(String cpuCapacity) {
        this.cpuCapacity = cpuCapacity;
    }

    public String getMemoryCapacity() {
        return memoryCapacity;
    }

    public void setMemoryCapacity(String memoryCapacity) {
        this.memoryCapacity = memoryCapacity;
    }

    public String getPodCapacity() {
        return podCapacity;
    }

    public void setPodCapacity(String podCapacity) {
        this.podCapacity = podCapacity;
    }

    public String getCpuAllocatable() {
        return cpuAllocatable;
    }

    public void setCpuAllocatable(String cpuAllocatable) {
        this.cpuAllocatable = cpuAllocatable;
    }

    public String getMemoryAllocatable() {
        return memoryAllocatable;
    }

    public void setMemoryAllocatable(String memoryAllocatable) {
        this.memoryAllocatable = memoryAllocatable;
    }

    public String getPodAllocatable() {
        return podAllocatable;
    }

    public void setPodAllocatable(String podAllocatable) {
        this.podAllocatable = podAllocatable;
    }

    public Map<String, String> getLabels() {
        return labels;
    }

    public void setLabels(Map<String, String> labels) {
        this.labels = labels;
    }

    public List<K8sTaint> getTaints() {
        return taints;
    }

    public void setTaints(List<K8sTaint> taints) {
        this.taints = taints;
    }

    public boolean isUnschedulable() {
        return unschedulable;
    }

    public void setUnschedulable(boolean unschedulable) {
        this.unschedulable = unschedulable;
    }
}
