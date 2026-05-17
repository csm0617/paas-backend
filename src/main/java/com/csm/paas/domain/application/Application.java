package com.csm.paas.domain.application;

import java.util.List;
import java.util.Objects;

public record Application(
        String name,
        String namespace,
        String description,
        List<ApplicationService> services
) {
    public Application {
        Objects.requireNonNull(name, "应用名称不能为空");
        Objects.requireNonNull(namespace, "命名空间不能为空");
        if (name.isBlank()) {
            throw new IllegalArgumentException("应用名称不能为空白");
        }
        if (namespace.isBlank()) {
            throw new IllegalArgumentException("命名空间不能为空白");
        }
    }

    public static Application create(String name, String namespace, String description, List<ApplicationService> services) {
        Objects.requireNonNull(services, "服务列表不能为空");
        if (services.isEmpty()) {
            throw new IllegalArgumentException("应用至少需要包含一个服务");
        }
        return new Application(name, namespace, description, services);
    }

    public static Application restore(String name, String namespace, String description, List<ApplicationService> services) {
        return new Application(name, namespace, description, services);
    }
}
