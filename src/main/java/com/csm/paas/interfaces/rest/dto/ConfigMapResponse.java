package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.configmap.K8sConfigMap;

import java.util.Map;

public record ConfigMapResponse(
        String name,
        String namespace,
        Map<String, String> data,
        Map<String, String> labels,
        String creationTimestamp
) {
    public static ConfigMapResponse from(K8sConfigMap configMap) {
        return new ConfigMapResponse(
                configMap.getName(),
                configMap.getNamespace(),
                configMap.getData(),
                configMap.getLabels(),
                configMap.getCreationTimestamp()
        );
    }
}
