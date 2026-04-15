package com.csm.paas.application.dto;

public record CreateDeploymentCommand(
        String name,
        String namespace,
        String image,
        int port,
        int replicas
) {}
