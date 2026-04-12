package com.csm.paas.domain.pod;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PodRepository {
    List<Pod> findByNamespace(String namespace);
    List<Pod> findByNamespaceAndLabel(String namespace, Map<String, String> labels);
    Optional<Pod> findByNameAndNamespace(String name, String namespace);
    boolean delete(String name, String namespace);
    String getLogs(String name, String namespace, int tailLines);
}
