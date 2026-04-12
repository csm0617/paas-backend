package com.csm.paas.application.service;

public class ApplicationNotFoundException extends RuntimeException {
    
    private final String appName;
    private final String namespace;

    public ApplicationNotFoundException(String appName, String namespace) {
        super(String.format("Application '%s' not found in namespace '%s'", appName, namespace));
        this.appName = appName;
        this.namespace = namespace;
    }

    public String getAppName() {
        return appName;
    }

    public String getNamespace() {
        return namespace;
    }
}
