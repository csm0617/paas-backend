package com.csm.paas.domain.application;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository {
    void save(Application application);
    Optional<Application> findByNameAndNamespace(String name, String namespace);
    List<Application> findByNamespace(String namespace);
    void delete(String name, String namespace);
}
