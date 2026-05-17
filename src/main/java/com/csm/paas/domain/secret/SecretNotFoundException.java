package com.csm.paas.domain.secret;

public class SecretNotFoundException extends RuntimeException {

    private final String name;
    private final String namespace;

    public SecretNotFoundException(String name, String namespace) {
        super(String.format("Secret '%s' not found in namespace '%s'", name, namespace));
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
