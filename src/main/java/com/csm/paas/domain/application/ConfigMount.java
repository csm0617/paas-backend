package com.csm.paas.domain.application;

public record ConfigMount(String mountPath, boolean subPath, String configMapName, String key, Integer defaultMode) {}