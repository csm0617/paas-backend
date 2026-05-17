package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.secret.K8sSecret;

import java.util.Map;
import java.util.stream.Collectors;

public record SecretResponse(
        String name,
        String namespace,
        Map<String, String> data,
        String creationTimestamp
) {
    private static final String MASK = "******";

    public static SecretResponse from(K8sSecret secret) {
        return new SecretResponse(
                secret.getName(),
                secret.getNamespace(),
                maskData(secret.getData()),
                secret.getCreationTimestamp()
        );
    }

    private static Map<String, String> maskData(Map<String, String> data) {
        if (data == null) {
            return null;
        }
        return data.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> MASK));
    }
}
