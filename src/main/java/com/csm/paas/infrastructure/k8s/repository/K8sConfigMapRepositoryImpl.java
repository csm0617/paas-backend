package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.configmap.ConfigMapRepository;
import com.csm.paas.domain.configmap.K8sConfigMap;
import io.fabric8.kubernetes.api.model.ConfigMap;
import io.fabric8.kubernetes.api.model.ConfigMapBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class K8sConfigMapRepositoryImpl implements ConfigMapRepository {

    private final KubernetesClient client;

    public K8sConfigMapRepositoryImpl(KubernetesClient client) {
        this.client = client;
    }

    @Override
    public List<K8sConfigMap> list(String namespace) {
        return client.configMaps().inNamespace(namespace).list().getItems().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public K8sConfigMap get(String namespace, String name) {
        ConfigMap cm = client.configMaps().inNamespace(namespace).withName(name).get();
        if (cm == null) {
            return null;
        }
        return toDomain(cm);
    }

    @Override
    public K8sConfigMap create(String namespace, K8sConfigMap configMap) {
        ConfigMap cm = new ConfigMapBuilder()
                .withNewMetadata()
                .withName(configMap.getName())
                .withNamespace(namespace)
                .withLabels(configMap.getLabels())
                .endMetadata()
                .withData(configMap.getData())
                .build();

        ConfigMap created = client.configMaps().inNamespace(namespace).resource(cm).create();
        return toDomain(created);
    }

    @Override
    public K8sConfigMap update(String namespace, K8sConfigMap configMap) {
        ConfigMap cm = new ConfigMapBuilder()
                .withNewMetadata()
                .withName(configMap.getName())
                .withNamespace(namespace)
                .withLabels(configMap.getLabels())
                .endMetadata()
                .withData(configMap.getData())
                .build();

        ConfigMap updated = client.configMaps().inNamespace(namespace).resource(cm).serverSideApply();
        return toDomain(updated);
    }

    @Override
    public void delete(String namespace, String name) {
        client.configMaps().inNamespace(namespace).withName(name).delete();
    }

    private K8sConfigMap toDomain(ConfigMap cm) {
        K8sConfigMap domainCm = new K8sConfigMap();
        if (cm.getMetadata() != null) {
            domainCm.setName(cm.getMetadata().getName());
            domainCm.setNamespace(cm.getMetadata().getNamespace());
            domainCm.setLabels(cm.getMetadata().getLabels());
            domainCm.setCreationTimestamp(cm.getMetadata().getCreationTimestamp());
        }
        domainCm.setData(cm.getData());
        return domainCm;
    }
}
