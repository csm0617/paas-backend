package com.csm.paas.domain.application;

import java.util.List;
import java.util.Map;

public record ConfigSpec(
        Map<String, String> configs,
        Map<String, String> secrets,
        List<ConfigMount> configMounts,
        List<SecretMount> secretMounts
) {
    public ConfigSpec {
        if (configs == null) configs = Map.of();
        if (secrets == null) secrets = Map.of();
        if (configMounts == null) configMounts = List.of();
        if (secretMounts == null) secretMounts = List.of();
    }
}
