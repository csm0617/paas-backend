package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.secret.K8sSecret;
import com.csm.paas.domain.secret.SecretRepository;
import io.fabric8.kubernetes.api.model.Secret;
import io.fabric8.kubernetes.api.model.SecretBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class K8sSecretRepository implements SecretRepository {

    private final KubernetesClient client;

    public K8sSecretRepository(KubernetesClient client) {
        this.client = client;
    }

    @Override
    public List<K8sSecret> list(String namespace) {
        return client.secrets().inNamespace(namespace).list().getItems().stream()
                .map(this::mapToDomain)
                .collect(Collectors.toList());
    }

    @Override
    public K8sSecret get(String namespace, String name) {
        Secret secret = client.secrets().inNamespace(namespace).withName(name).get();
        if (secret == null) {
            throw new RuntimeException("Secret not found: " + name);
        }
        return mapToDomain(secret);
    }

    @Override
    public K8sSecret create(String namespace, K8sSecret secret) {
        Map<String, String> encodedData = new HashMap<>();
        if (secret.getData() != null) {
            secret.getData().forEach((k, v) -> {
                encodedData.put(k, Base64.getEncoder().encodeToString(v.getBytes()));
            });
        }
        
        Secret k8sSecret = new SecretBuilder()
                .withNewMetadata()
                .withName(secret.getName())
                .withNamespace(namespace)
                .endMetadata()
                .withData(encodedData)
                .withType("Opaque")
                .build();

        Secret created = client.secrets().inNamespace(namespace).resource(k8sSecret).create();
        return mapToDomain(created);
    }

    @Override
    public K8sSecret update(String namespace, K8sSecret secret) {
        Map<String, String> encodedData = new HashMap<>();
        if (secret.getData() != null) {
            secret.getData().forEach((k, v) -> {
                encodedData.put(k, Base64.getEncoder().encodeToString(v.getBytes()));
            });
        }
        
        Secret k8sSecret = new SecretBuilder()
                .withNewMetadata()
                .withName(secret.getName())
                .withNamespace(namespace)
                .endMetadata()
                .withData(encodedData)
                .withType("Opaque")
                .build();

        Secret updated = client.secrets().inNamespace(namespace).resource(k8sSecret).update();
        return mapToDomain(updated);
    }

    @Override
    public void delete(String namespace, String name) {
        client.secrets().inNamespace(namespace).withName(name).delete();
    }

    private K8sSecret mapToDomain(Secret secret) {
        Map<String, String> decodedData = new HashMap<>();
        if (secret.getData() != null) {
            secret.getData().forEach((k, v) -> {
                try {
                    decodedData.put(k, new String(Base64.getDecoder().decode(v)));
                } catch (IllegalArgumentException e) {
                    decodedData.put(k, "<binary data>");
                }
            });
        }

        return new K8sSecret(
                secret.getMetadata().getName(),
                secret.getMetadata().getNamespace(),
                decodedData,
                secret.getMetadata().getCreationTimestamp()
        );
    }
}