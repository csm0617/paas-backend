package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.network.K8sService;

import java.util.List;
import java.util.Map;

public record ServiceResponse(
        String name,
        String namespace,
        String type,
        String clusterIP,
        List<String> externalIPs,
        List<PortSummary> ports,
        Map<String, String> selector
) {
    public static ServiceResponse from(K8sService svc) {
        return new ServiceResponse(
                svc.getName(),
                svc.getNamespace(),
                svc.getType(),
                svc.getClusterIP(),
                svc.getExternalIPs(),
                svc.getPorts() != null ? svc.getPorts().stream().map(PortSummary::from).collect(java.util.stream.Collectors.toList()) : List.of(),
                svc.getSelector()
        );
    }

    public record PortSummary(
            String name,
            Integer port,
            Integer targetPort,
            Integer nodePort,
            String protocol
    ) {
        public static PortSummary from(K8sService.ServicePort p) {
            return new PortSummary(p.getName(), p.getPort(), p.getTargetPort(), p.getNodePort(), p.getProtocol());
        }
    }
}
