package com.csm.paas.domain.network;

public class ServiceNotFoundException extends RuntimeException {

    private final String name;
    private final String namespace;

    public ServiceNotFoundException(String name, String namespace) {
        super(String.format("Service '%s' not found in namespace '%s'", name, namespace));
        this.name = name;
        this.namespace = namespace;
    }

    public String getName() {
        return name;
    }

    public String getNamespace() {
        return namespace;
    }
}
