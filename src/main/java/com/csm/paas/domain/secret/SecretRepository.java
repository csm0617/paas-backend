package com.csm.paas.domain.secret;

import java.util.List;

public interface SecretRepository {
    List<K8sSecret> list(String namespace);
    K8sSecret get(String namespace, String name);
    K8sSecret create(String namespace, K8sSecret secret);
    K8sSecret update(String namespace, K8sSecret secret);
    void delete(String namespace, String name);
}