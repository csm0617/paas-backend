package com.csm.paas.application.dto;

import java.util.Map;

public record CreateDeploymentCommand(
        String name,
        String namespace,
        String image,
        int port,
        int replicas,
        String requestsCpu,
        String requestsMemory,
        String limitsCpu,
        String limitsMemory,
        Map<String, String> nodeSelector,
        String affinityJson,
        String tolerationsJson
) {}
