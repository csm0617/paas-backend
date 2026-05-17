package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.namespace.Namespace;
import com.csm.paas.domain.namespace.NamespaceRepository;
import io.fabric8.kubernetes.api.model.NamespaceBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class K8sNamespaceRepository implements NamespaceRepository {

    private final KubernetesClient client;

    public K8sNamespaceRepository(KubernetesClient client) {
        this.client = client;
    }

    @Override
    public Namespace save(Namespace namespace) {
        io.fabric8.kubernetes.api.model.Namespace k8sNs = new NamespaceBuilder()
                .withNewMetadata()
                .withName(namespace.name())
                .withLabels(namespace.labels())
                .endMetadata()
                .build();

        io.fabric8.kubernetes.api.model.Namespace applied = client.namespaces()
                .resource(k8sNs)
                .serverSideApply();

        return toDomain(applied);
    }

    @Override
    public Optional<Namespace> findByName(String name) {
        io.fabric8.kubernetes.api.model.Namespace k8sNs = client.namespaces().withName(name).get();
        if (k8sNs == null) {
            return Optional.empty();
        }
        return Optional.of(toDomain(k8sNs));
    }

    @Override
    public List<Namespace> findAll() {
        return client.namespaces().list().getItems().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void delete(String name) {
        client.namespaces().withName(name).delete();
    }

    private Namespace toDomain(io.fabric8.kubernetes.api.model.Namespace k8sNs) {
        String name = null;
        Map<String, String> labels = null;
        String status = null;
        if (k8sNs.getMetadata() != null) {
            name = k8sNs.getMetadata().getName();
            labels = k8sNs.getMetadata().getLabels();
        }
        if (k8sNs.getStatus() != null) {
            status = k8sNs.getStatus().getPhase();
        }
        return Namespace.restore(name, status, labels, null, null, null);
    }
}
