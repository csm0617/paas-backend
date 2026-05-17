package com.csm.paas.interfaces.rest.dto;

import com.csm.paas.domain.event.K8sEvent;

public record EventResponse(
        String namespace,
        String name,
        String type,
        String reason,
        String message,
        String involvedObjectKind,
        String involvedObjectName,
        String lastTimestamp
) {
    public static EventResponse from(K8sEvent event) {
        return new EventResponse(
                event.getNamespace(),
                event.getName(),
                event.getType(),
                event.getReason(),
                event.getMessage(),
                event.getInvolvedObjectKind(),
                event.getInvolvedObjectName(),
                event.getLastTimestamp()
        );
    }
}
