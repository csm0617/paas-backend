package com.csm.paas.application.service;

import com.csm.paas.domain.secret.K8sSecret;
import com.csm.paas.domain.secret.SecretRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SecretAppService {

    private final SecretRepository repository;

    public SecretAppService(SecretRepository repository) {
        this.repository = repository;
    }

    public List<K8sSecret> listSecrets(String namespace) {
        return repository.list(namespace);
    }

    public K8sSecret getSecret(String namespace, String name) {
        return repository.get(namespace, name);
    }

    public K8sSecret createSecret(String namespace, K8sSecret secret) {
        return repository.create(namespace, secret);
    }

    public K8sSecret updateSecret(String namespace, K8sSecret secret) {
        return repository.update(namespace, secret);
    }

    public void deleteSecret(String namespace, String name) {
        repository.delete(namespace, name);
    }
}