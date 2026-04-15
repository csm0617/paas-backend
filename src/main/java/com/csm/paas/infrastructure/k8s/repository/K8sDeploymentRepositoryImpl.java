package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.application.dto.CreateDeploymentCommand;
import com.csm.paas.domain.deployment.K8sDeployment;
import com.csm.paas.domain.deployment.DeploymentRepository;
import io.fabric8.kubernetes.api.model.ContainerBuilder;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class K8sDeploymentRepositoryImpl implements DeploymentRepository {

    private final KubernetesClient kubernetesClient;

    public K8sDeploymentRepositoryImpl(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @Override
    public List<K8sDeployment> list(String namespace) {
        return kubernetesClient.apps().deployments().inNamespace(namespace).list().getItems().stream()
                .map(this::mapToDomain)
                .collect(Collectors.toList());
    }

    @Override
    public K8sDeployment get(String namespace, String name) {
        Deployment deployment = kubernetesClient.apps().deployments().inNamespace(namespace).withName(name).get();
        if (deployment == null) {
            throw new IllegalArgumentException("Deployment not found: " + name);
        }
        return mapToDomain(deployment);
    }

    @Override
    public K8sDeployment create(String namespace, CreateDeploymentCommand command) {
        Deployment deployment = new DeploymentBuilder()
                .withNewMetadata()
                .withName(command.name())
                .withNamespace(namespace)
                .withLabels(Map.of("app", command.name()))
                .endMetadata()
                .withNewSpec()
                .withReplicas(command.replicas())
                .withNewSelector().withMatchLabels(Map.of("app", command.name())).endSelector()
                .withNewTemplate()
                .withNewMetadata().withLabels(Map.of("app", command.name())).endMetadata()
                .withNewSpec()
                .withContainers(new ContainerBuilder()
                        .withName(command.name())
                        .withImage(command.image())
                        .addNewPort().withContainerPort(command.port()).endPort()
                        .build())
                .endSpec()
                .endTemplate()
                .endSpec()
                .build();

        Deployment created = kubernetesClient.apps().deployments().inNamespace(namespace).resource(deployment).create();
        return mapToDomain(created);
    }

    @Override
    public void delete(String namespace, String name) {
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(name).delete();
    }

    @Override
    public void scale(String namespace, String name, int replicas) {
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(name).scale(replicas);
    }

    @Override
    public void updateImage(String namespace, String name, String image) {
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(name)
                .rolling()
                .updateImage(Map.of(name, image));
    }

    @Override
    public void restart(String namespace, String name) {
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(name)
                .rolling()
                .restart();
    }

    private K8sDeployment mapToDomain(Deployment deployment) {
        K8sDeployment domain = new K8sDeployment();
        domain.setName(deployment.getMetadata().getName());
        domain.setNamespace(deployment.getMetadata().getNamespace());
        domain.setCreationTimestamp(deployment.getMetadata().getCreationTimestamp());

        if (deployment.getSpec() != null) {
            domain.setReplicas(deployment.getSpec().getReplicas() != null ? deployment.getSpec().getReplicas() : 1);
            if (deployment.getSpec().getTemplate().getSpec() != null && !deployment.getSpec().getTemplate().getSpec().getContainers().isEmpty()) {
                domain.setImage(deployment.getSpec().getTemplate().getSpec().getContainers().get(0).getImage());
            }
        }

        if (deployment.getStatus() != null) {
            domain.setReadyReplicas(deployment.getStatus().getReadyReplicas() != null ? deployment.getStatus().getReadyReplicas() : 0);
            
            // Derive a simple status
            if (domain.getReplicas() == 0) {
                domain.setStatus("Stopped");
            } else if (domain.getReadyReplicas() == domain.getReplicas()) {
                domain.setStatus("Running");
            } else {
                domain.setStatus("Pending/Updating");
            }
        } else {
            domain.setReadyReplicas(0);
            domain.setStatus("Unknown");
        }

        return domain;
    }
}
