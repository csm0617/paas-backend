package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.application.Application;
import com.csm.paas.domain.application.ApplicationService;
import com.csm.paas.domain.application.ContainerSpec;

import java.util.List;
import java.util.stream.Collectors;

public record ApplicationResponse(
        String name,
        String namespace,
        String description,
        List<ServiceSummary> services
) {
    public static ApplicationResponse from(Application app) {
        return new ApplicationResponse(
                app.name(),
                app.namespace(),
                app.description(),
                app.services().stream().map(ServiceSummary::from).collect(Collectors.toList())
        );
    }

    public record ServiceSummary(
            String name,
            String version,
            int replicas,
            String status,
            List<String> images
    ) {
        public static ServiceSummary from(ApplicationService svc) {
            return new ServiceSummary(
                    svc.name(),
                    svc.version(),
                    svc.replicas(),
                    svc.status().name(),
                    svc.containers().stream().map(ContainerSpec::image).collect(Collectors.toList())
            );
        }
    }
}
