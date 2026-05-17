package com.csm.paas.domain.network;

import java.util.List;

public record IngressSpec(
        String name,
        List<IngressRuleSpec> rules
) {
    public record IngressRuleSpec(
            String host,
            String path,
            String pathType,
            String serviceName,
            Integer servicePort
    ) {}
}
