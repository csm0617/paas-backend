package com.csm.paas.domain.application;

public record ScalingPolicy(int minReplicas, int maxReplicas, Integer targetCpuUtilization, Integer targetMemoryUtilization) {
    public ScalingPolicy {
        if (minReplicas < 0) {
            throw new IllegalArgumentException("Min replicas cannot be negative");
        }
        if (maxReplicas < minReplicas) {
            throw new IllegalArgumentException("Max replicas must be greater than or equal to min replicas");
        }
    }
    
    // Legacy constructor for manual scaling
    public ScalingPolicy(int replicas, int maxReplicas) {
        this(replicas, maxReplicas, null, null);
    }
}
