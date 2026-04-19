package com.csm.paas.domain.application;

public record SecretMount(String mountPath, boolean subPath, String secretName, String key, Integer defaultMode) {}