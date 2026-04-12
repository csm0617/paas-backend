package com.csm.paas.domain.namespace;

import java.util.List;
import java.util.Optional;

public interface NamespaceRepository {
    Namespace save(Namespace namespace);
    Optional<Namespace> findByName(String name);
    List<Namespace> findAll();
    void delete(String name);
}
