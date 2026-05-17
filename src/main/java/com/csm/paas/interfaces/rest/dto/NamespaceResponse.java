package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.namespace.Namespace;

import java.util.Map;

public record NamespaceResponse(
        String name,
        String status,
        Map<String, String> labels,
        Object resourceQuotaSpec,
        Object limitRangeSpec,
        Object networkPolicySpec
) {
    public static NamespaceResponse from(Namespace ns) {
        return new NamespaceResponse(
                ns.name(),
                ns.status(),
                ns.labels(),
                ns.resourceQuotaSpec(),
                ns.limitRangeSpec(),
                ns.networkPolicySpec()
        );
    }
}
