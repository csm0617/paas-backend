package com.csm.paas.application.service;

import com.csm.paas.domain.application.ProbeSpec;
import java.util.Map;

public record DeployCommand(
        String name,
        String namespace,
        String image,
        int port,
        int replicas,
        int maxReplicas,
        Map<String, String> env,
        Map<String, String> configs,
        Map<String, String> secrets,
        ProbeSpec livenessProbe,
        ProbeSpec readinessProbe,
        String requestsCpu,
        String requestsMemory,
        String limitsCpu,
        String limitsMemory,
        Map<String, String> nodeSelector,
        String affinityJson,
        String tolerationsJson,
        Integer targetCpuUtilization,
        Integer targetMemoryUtilization,
        Boolean enableService,
        String serviceType,
        Boolean enableIngress,
        String ingressDomain
) {}
