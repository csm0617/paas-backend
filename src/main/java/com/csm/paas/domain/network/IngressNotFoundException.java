package com.csm.paas.domain.network;

public class IngressNotFoundException extends RuntimeException {

    private final String name;
    private final String namespace;

    public IngressNotFoundException(String name, String namespace) {
        super(String.format("Ingress '%s' not found in namespace '%s'", name, namespace));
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
