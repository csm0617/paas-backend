package com.csm.paas.application.service;

import com.csm.paas.domain.configmap.ConfigMapRepository;
import com.csm.paas.domain.configmap.K8sConfigMap;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConfigMapAppService {

    private final ConfigMapRepository repository;

    public ConfigMapAppService(ConfigMapRepository repository) {
        this.repository = repository;
    }

    public List<K8sConfigMap> listConfigMaps(String namespace) {
        return repository.list(namespace);
    }

    public K8sConfigMap getConfigMap(String namespace, String name) {
        return repository.get(namespace, name);
    }

    public K8sConfigMap createConfigMap(String namespace, K8sConfigMap configMap) {
        return repository.create(namespace, configMap);
    }

    public K8sConfigMap updateConfigMap(String namespace, K8sConfigMap configMap) {
        return repository.update(namespace, configMap);
    }

    public void deleteConfigMap(String namespace, String name) {
        repository.delete(namespace, name);
    }
}
