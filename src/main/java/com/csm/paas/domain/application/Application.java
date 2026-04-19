package com.csm.paas.domain.application;

import java.util.List;

public record Application(
        String name,
        String namespace,
        String description,
        List<ApplicationService> services
) {
    public static Application create(String name, String namespace, String description, List<ApplicationService> services) {
        return new Application(name, namespace, description, services);
    }
    public static Application restore(String name, String namespace, String description, List<ApplicationService> services) {
        return new Application(name, namespace, description, services);
    }
}
