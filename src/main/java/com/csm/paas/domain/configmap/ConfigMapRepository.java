package com.csm.paas.domain.configmap;

import java.util.List;

public interface ConfigMapRepository {
    List<K8sConfigMap> list(String namespace);
    K8sConfigMap get(String namespace, String name);
    K8sConfigMap create(String namespace, K8sConfigMap configMap);
    K8sConfigMap update(String namespace, K8sConfigMap configMap);
    void delete(String namespace, String name);
}
