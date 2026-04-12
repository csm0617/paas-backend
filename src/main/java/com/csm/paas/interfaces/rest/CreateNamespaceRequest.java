package com.csm.paas.interfaces.rest;

import com.csm.paas.domain.namespace.LimitRangeSpec;
import com.csm.paas.domain.namespace.NetworkPolicySpec;
import com.csm.paas.domain.namespace.ResourceQuotaSpec;

import java.util.Map;

public record CreateNamespaceRequest(
        String name,
        Map<String, String> labels,
        ResourceQuotaSpec resourceQuotaSpec,
        LimitRangeSpec limitRangeSpec,
        NetworkPolicySpec networkPolicySpec
) {
}
