package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.deployment.K8sDeployment;

public record DeploymentResponse(
        String name,
        String namespace,
        int replicas,
        int readyReplicas,
        String image,
        String creationTimestamp,
        String status
) {
    public static DeploymentResponse from(K8sDeployment dep) {
        return new DeploymentResponse(
                dep.getName(),
                dep.getNamespace(),
                dep.getReplicas(),
                dep.getReadyReplicas(),
                dep.getImage(),
                dep.getCreationTimestamp(),
                dep.getStatus()
        );
    }
}
