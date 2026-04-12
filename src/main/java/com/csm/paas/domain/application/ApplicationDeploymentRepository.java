package com.csm.paas.domain.application;

import java.util.List;
import java.util.Optional;

public interface ApplicationDeploymentRepository {
    void save(ApplicationDeployment deployment);
    Optional<ApplicationDeployment> findById(DeploymentId id);
    Optional<ApplicationDeployment> findByNameAndNamespace(String name, String namespace);
    List<ApplicationDeployment> findByNamespace(String namespace);
    void delete(DeploymentId id);
}
