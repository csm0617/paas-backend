package com.csm.paas.application.service;

import com.csm.paas.domain.event.EventRepository;
import com.csm.paas.domain.event.K8sEvent;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EventAppService {

    private final EventRepository eventRepository;

    public EventAppService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public List<K8sEvent> list(String namespace, String involvedObjectKind, String involvedObjectName, String type, String reason, Integer limit) {
        int safeLimit = limit == null ? 50 : Math.max(1, Math.min(limit, 200));
        return eventRepository.list(namespace, involvedObjectKind, involvedObjectName, type, reason, safeLimit);
    }
}
