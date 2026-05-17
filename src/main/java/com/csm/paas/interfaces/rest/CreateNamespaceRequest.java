package com.csm.paas.interfaces.rest;

import com.csm.paas.domain.namespace.LimitRangeSpec;
import com.csm.paas.domain.namespace.NetworkPolicySpec;
import com.csm.paas.domain.namespace.ResourceQuotaSpec;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record CreateNamespaceRequest(
        @NotBlank(message = "命名空间名称不能为空") String name,
        Map<String, String> labels,
        ResourceQuotaSpec resourceQuotaSpec,
        LimitRangeSpec limitRangeSpec,
        NetworkPolicySpec networkPolicySpec
) {
}
