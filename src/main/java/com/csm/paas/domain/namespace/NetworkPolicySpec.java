package com.csm.paas.domain.namespace;

import java.util.List;

public record NetworkPolicySpec(
        List<String> ingressRules,
        List<String> egressRules
) {
}
