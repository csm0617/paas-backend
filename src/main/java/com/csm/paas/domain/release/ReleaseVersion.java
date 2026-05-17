package com.csm.paas.domain.release;

public record ReleaseVersion(
        String id,
        String releaseId,
        String versionName,
        String image,
        int replicas,
        String requestsCpu,
        String requestsMemory,
        String limitsCpu,
        String limitsMemory
) {}
