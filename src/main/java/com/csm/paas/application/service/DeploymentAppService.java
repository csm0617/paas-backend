package com.csm.paas.application.service;

import com.csm.paas.application.dto.CreateDeploymentCommand;
import com.csm.paas.domain.deployment.DeploymentSpec;
import com.csm.paas.domain.deployment.K8sDeployment;
import com.csm.paas.domain.deployment.DeploymentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeploymentAppService {

    private final DeploymentRepository deploymentRepository;

    public DeploymentAppService(DeploymentRepository deploymentRepository) {
        this.deploymentRepository = deploymentRepository;
    }

    public List<K8sDeployment> list(String namespace) {
        return deploymentRepository.list(namespace);
    }

    public K8sDeployment get(String namespace, String name) {
        return deploymentRepository.get(namespace, name);
    }

    public K8sDeployment create(String namespace, CreateDeploymentCommand command) {
        DeploymentSpec spec = new DeploymentSpec(
                command.name(),
                command.namespace(),
                command.image(),
                List.of(new com.csm.paas.domain.application.ContainerPort(command.port(), "TCP")),
                command.replicas(),
                command.requestsCpu(),
                command.requestsMemory(),
                command.limitsCpu(),
                command.limitsMemory(),
                command.nodeSelector(),
                command.affinityJson(),
                command.tolerationsJson(),
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        return deploymentRepository.create(namespace, spec);
    }

    public void delete(String namespace, String name) {
        deploymentRepository.delete(namespace, name);
    }

    public void scale(String namespace, String name, int replicas) {
        deploymentRepository.scale(namespace, name, replicas);
    }

    public void updateImage(String namespace, String name, String image) {
        deploymentRepository.updateImage(namespace, name, image);
    }

    public void restart(String namespace, String name) {
        deploymentRepository.restart(namespace, name);
    }
}
