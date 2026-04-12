package com.csm.paas.application.service;

public class NamespaceNotFoundException extends RuntimeException {
    
    public NamespaceNotFoundException(String message) {
        super(message);
    }

    public NamespaceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
