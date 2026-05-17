package com.csm.paas.domain.deployment;

public class DeploymentNotFoundException extends RuntimeException {

    private final String name;
    private final String namespace;

    public DeploymentNotFoundException(String name, String namespace) {
        super(String.format("Deployment '%s' not found in namespace '%s'", name, namespace));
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
