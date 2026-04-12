package com.csm.paas.application.service;

public class PodNotFoundException extends RuntimeException {
    public PodNotFoundException(String message) {
        super(message);
    }
}
