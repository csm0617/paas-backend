package com.csm.paas.domain.application;

import java.util.Map;

public record SchedulingSpec(
        Map<String, String> nodeSelector,
        String affinityJson,
        String tolerationsJson
) {
    public SchedulingSpec {
        if (nodeSelector == null) nodeSelector = Map.of();
        if (affinityJson == null) affinityJson = "";
        if (tolerationsJson == null) tolerationsJson = "";
    }
}
