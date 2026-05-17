package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.network.K8sIngress;

import java.util.List;

public record IngressResponse(
        String name,
        String namespace,
        List<String> hosts,
        List<String> paths,
        List<String> loadBalancerIPs
) {
    public static IngressResponse from(K8sIngress ingress) {
        return new IngressResponse(
                ingress.getName(),
                ingress.getNamespace(),
                ingress.getHosts(),
                ingress.getPaths(),
                ingress.getLoadBalancerIPs()
        );
    }
}
