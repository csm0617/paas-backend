package com.csm.paas.domain.configmap;

public class ConfigMapNotFoundException extends RuntimeException {

    private final String name;
    private final String namespace;

    public ConfigMapNotFoundException(String name, String namespace) {
        super(String.format("ConfigMap '%s' not found in namespace '%s'", name, namespace));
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
