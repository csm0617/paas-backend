package com.csm.paas.domain.deployment;

import com.csm.paas.application.dto.CreateDeploymentCommand;
import java.util.List;

public interface DeploymentRepository {
    List<K8sDeployment> list(String namespace);
    K8sDeployment get(String namespace, String name);
    K8sDeployment create(String namespace, CreateDeploymentCommand command);
    void delete(String namespace, String name);
    void scale(String namespace, String name, int replicas);
    void updateImage(String namespace, String name, String image);
    void restart(String namespace, String name);
}
