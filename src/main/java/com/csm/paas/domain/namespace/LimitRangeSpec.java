package com.csm.paas.domain.namespace;

import java.util.Map;

public record LimitRangeSpec(
        Map<String, String> defaultLimits,
        Map<String, String> defaultRequests
) {
}
