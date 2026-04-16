package com.csm.paas.domain.pod;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PodRepository {
    List<K8sPod> findByNamespace(String namespace);
    List<K8sPod> findByNamespaceAndLabel(String namespace, Map<String, String> labels);
    Optional<K8sPod> findByNameAndNamespace(String name, String namespace);
    boolean delete(String name, String namespace);
    String getLogs(String name, String namespace, int tailLines);
}
