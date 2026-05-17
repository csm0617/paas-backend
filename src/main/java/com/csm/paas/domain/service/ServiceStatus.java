package com.csm.paas.domain.service;

public enum ServiceStatus {
    PENDING,
    RUNNING,
    DEGRADED,
    UNHEALTHY,
    UNKNOWN,
    STOPPED
}
