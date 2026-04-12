package com.csm.paas.domain.application;

public record NetworkSpec(
        Boolean enableService,
        String serviceType,
        Boolean enableIngress,
        String ingressDomain
) {
    public NetworkSpec {
        if (enableService == null) enableService = false;
        if (serviceType == null) serviceType = "ClusterIP";
        if (enableIngress == null) enableIngress = false;
    }
}
