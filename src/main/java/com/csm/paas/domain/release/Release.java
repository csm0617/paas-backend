package com.csm.paas.domain.release;

import java.time.Instant;

public record Release(
        String id,
        String serviceId,
        long seq,
        String strategy,
        ReleaseStatus status,
        String deploymentId,
        String statusReason,
        String statusMessage,
        Instant startedAt,
        Instant finishedAt,
        String rolledBackFromReleaseId
) {}
