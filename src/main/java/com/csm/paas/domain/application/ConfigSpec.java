package com.csm.paas.domain.application;

import java.util.Map;

public record ConfigSpec(Map<String, String> configs, Map<String, String> secrets) {
    public ConfigSpec {
        if (configs == null) configs = Map.of();
        if (secrets == null) secrets = Map.of();
    }
}
