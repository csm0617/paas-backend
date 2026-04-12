package com.csm.paas.domain.namespace;

import java.util.Map;

public class Namespace {
    private String name;
    private String status;
    private Map<String, String> labels;
    private ResourceQuotaSpec resourceQuotaSpec;
    private LimitRangeSpec limitRangeSpec;
    private NetworkPolicySpec networkPolicySpec;

    public Namespace() {
    }

    public Namespace(String name, String status, Map<String, String> labels,
                     ResourceQuotaSpec resourceQuotaSpec, LimitRangeSpec limitRangeSpec,
                     NetworkPolicySpec networkPolicySpec) {
        this.name = name;
        this.status = status;
        this.labels = labels;
        this.resourceQuotaSpec = resourceQuotaSpec;
        this.limitRangeSpec = limitRangeSpec;
        this.networkPolicySpec = networkPolicySpec;
    }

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

    public Map<String, String> getLabels() {
        return labels;
    }

    public void setLabels(Map<String, String> labels) {
        this.labels = labels;
    }

    public ResourceQuotaSpec getResourceQuotaSpec() {
        return resourceQuotaSpec;
    }

    public void setResourceQuotaSpec(ResourceQuotaSpec resourceQuotaSpec) {
        this.resourceQuotaSpec = resourceQuotaSpec;
    }

    public LimitRangeSpec getLimitRangeSpec() {
        return limitRangeSpec;
    }

    public void setLimitRangeSpec(LimitRangeSpec limitRangeSpec) {
        this.limitRangeSpec = limitRangeSpec;
    }

    public NetworkPolicySpec getNetworkPolicySpec() {
        return networkPolicySpec;
    }

    public void setNetworkPolicySpec(NetworkPolicySpec networkPolicySpec) {
        this.networkPolicySpec = networkPolicySpec;
    }
}
