package com.csm.paas.domain.application;

public record ResourcesSpec(
        String requestsCpu,
        String requestsMemory,
        String limitsCpu,
        String limitsMemory
) {}
