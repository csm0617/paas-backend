package com.csm.paas.domain.event;

import java.util.List;

public interface EventRepository {
    List<K8sEvent> list(
            String namespace,
            String involvedObjectKind,
            String involvedObjectName,
            String type,
            String reason,
            int limit
    );
}
