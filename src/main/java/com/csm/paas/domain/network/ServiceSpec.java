package com.csm.paas.domain.network;

import java.util.List;
import java.util.Map;

public record ServiceSpec(
        String name,
        String type,
        List<K8sService.ServicePort> ports,
        Map<String, String> selector
) {}
