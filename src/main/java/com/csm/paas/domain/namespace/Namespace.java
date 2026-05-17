package com.csm.paas.domain.namespace;

import java.util.Map;

public record Namespace(
        String name,
        String status,
        Map<String, String> labels,
        ResourceQuotaSpec resourceQuotaSpec,
        LimitRangeSpec limitRangeSpec,
        NetworkPolicySpec networkPolicySpec
) {
    public static Namespace create(String name, Map<String, String> labels,
                                   ResourceQuotaSpec resourceQuotaSpec,
                                   LimitRangeSpec limitRangeSpec,
                                   NetworkPolicySpec networkPolicySpec) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Namespace 名称不能为空");
        }
        return new Namespace(name, null, labels, resourceQuotaSpec, limitRangeSpec, networkPolicySpec);
    }

    public static Namespace restore(String name, String status, Map<String, String> labels,
                                    ResourceQuotaSpec resourceQuotaSpec,
                                    LimitRangeSpec limitRangeSpec,
                                    NetworkPolicySpec networkPolicySpec) {
        return new Namespace(name, status, labels, resourceQuotaSpec, limitRangeSpec, networkPolicySpec);
    }
}
