package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.event.EventRepository;
import com.csm.paas.domain.event.K8sEvent;
import io.fabric8.kubernetes.api.model.Event;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Repository
public class K8sEventRepositoryImpl implements EventRepository {

    private static final Logger log = LoggerFactory.getLogger(K8sEventRepositoryImpl.class);

    private final KubernetesClient kubernetesClient;

    public K8sEventRepositoryImpl(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @Override
    public List<K8sEvent> list(String namespace, String involvedObjectKind, String involvedObjectName, String type, String reason, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        List<Event> items = kubernetesClient.v1().events().inNamespace(namespace).list().getItems();

        return items.stream()
                .filter(e -> involvedObjectKind == null || involvedObjectKind.isBlank() || (e.getInvolvedObject() != null && involvedObjectKind.equalsIgnoreCase(e.getInvolvedObject().getKind())))
                .filter(e -> involvedObjectName == null || involvedObjectName.isBlank() || (e.getInvolvedObject() != null && involvedObjectName.equals(e.getInvolvedObject().getName())))
                .filter(e -> type == null || type.isBlank() || type.equalsIgnoreCase(e.getType()))
                .filter(e -> reason == null || reason.isBlank() || reason.equalsIgnoreCase(e.getReason()))
                .map(this::map)
                .sorted(Comparator.comparing(this::eventSortKey, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(safeLimit)
                .collect(Collectors.toList());
    }

    private K8sEvent map(Event e) {
        K8sEvent out = new K8sEvent();
        out.setNamespace(e.getMetadata() != null ? e.getMetadata().getNamespace() : null);
        out.setName(e.getMetadata() != null ? e.getMetadata().getName() : null);
        out.setType(e.getType());
        out.setReason(e.getReason());
        out.setMessage(e.getMessage());

        String time = firstNonBlank(
                e.getLastTimestamp(),
                e.getEventTime() != null ? e.getEventTime().toString() : null,
                e.getMetadata() != null ? e.getMetadata().getCreationTimestamp() : null
        );
        out.setLastTimestamp(time);

        if (e.getInvolvedObject() != null) {
            out.setInvolvedObjectKind(e.getInvolvedObject().getKind());
            out.setInvolvedObjectName(e.getInvolvedObject().getName());
        }
        return out;
    }

    private Instant eventSortKey(K8sEvent event) {
        return parseInstant(event.getLastTimestamp());
    }

    private Instant parseInstant(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(timestamp);
        } catch (Exception e) {
            log.warn("解析时间戳失败(Instant): {}", timestamp, e);
        }
        try {
            return OffsetDateTime.parse(timestamp).toInstant();
        } catch (Exception e) {
            log.warn("解析时间戳失败(OffsetDateTime): {}", timestamp, e);
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }
}
