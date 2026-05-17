package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.deployment.DeploymentNotFoundException;
import com.csm.paas.domain.deployment.DeploymentSpec;
import com.csm.paas.domain.deployment.K8sDeployment;
import com.csm.paas.domain.deployment.DeploymentRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.fabric8.kubernetes.api.model.Affinity;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.ContainerBuilder;
import io.fabric8.kubernetes.api.model.PodSpecBuilder;
import io.fabric8.kubernetes.api.model.Quantity;
import io.fabric8.kubernetes.api.model.ResourceRequirementsBuilder;
import io.fabric8.kubernetes.api.model.Toleration;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class K8sDeploymentRepositoryImpl implements DeploymentRepository {

    private final KubernetesClient kubernetesClient;
    private final ObjectMapper objectMapper;

    public K8sDeploymentRepositoryImpl(KubernetesClient kubernetesClient, ObjectMapper objectMapper) {
        this.kubernetesClient = kubernetesClient;
        this.objectMapper = objectMapper;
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
            throw new DeploymentNotFoundException(name, namespace);
        }
        return mapToDomain(deployment);
    }

    @Override
    public K8sDeployment create(String namespace, DeploymentSpec spec) {
        ContainerBuilder containerBuilder = new ContainerBuilder()
                .withName(spec.name())
                .withImage(spec.image())
                .addNewPort().withContainerPort(spec.primaryPort()).endPort();

        Map<String, Quantity> requests = new HashMap<>();
        Map<String, Quantity> limits = new HashMap<>();

        if (spec.requestsCpu() != null && !spec.requestsCpu().isBlank()) {
            requests.put("cpu", new Quantity(spec.requestsCpu()));
        }
        if (spec.requestsMemory() != null && !spec.requestsMemory().isBlank()) {
            requests.put("memory", new Quantity(spec.requestsMemory()));
        }
        if (spec.limitsCpu() != null && !spec.limitsCpu().isBlank()) {
            limits.put("cpu", new Quantity(spec.limitsCpu()));
        }
        if (spec.limitsMemory() != null && !spec.limitsMemory().isBlank()) {
            limits.put("memory", new Quantity(spec.limitsMemory()));
        }
        if (!requests.isEmpty() || !limits.isEmpty()) {
            ResourceRequirementsBuilder requirementsBuilder = new ResourceRequirementsBuilder();
            if (!requests.isEmpty()) {
                requirementsBuilder.withRequests(requests);
            }
            if (!limits.isEmpty()) {
                requirementsBuilder.withLimits(limits);
            }
            containerBuilder.withResources(requirementsBuilder.build());
        }

        Container container = containerBuilder.build();
        PodSpecBuilder podSpecBuilder = new PodSpecBuilder().withContainers(container);
        podSpecBuilder.withNodeSelector(spec.nodeSelector() != null ? spec.nodeSelector() : Map.of());

        if (spec.affinityJson() != null && !spec.affinityJson().isBlank()) {
            try {
                podSpecBuilder.withAffinity(objectMapper.readValue(spec.affinityJson(), Affinity.class));
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid affinityJson", e);
            }
        }
        if (spec.tolerationsJson() != null && !spec.tolerationsJson().isBlank()) {
            try {
                List<Toleration> tolerations = objectMapper.readValue(spec.tolerationsJson(), new TypeReference<List<Toleration>>() {});
                podSpecBuilder.withTolerations(tolerations);
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid tolerationsJson", e);
            }
        }

        Deployment deployment = new DeploymentBuilder()
                .withNewMetadata()
                .withName(spec.name())
                .withNamespace(namespace)
                .withLabels(Map.of("app", spec.name()))
                .endMetadata()
                .withNewSpec()
                .withReplicas(spec.replicas())
                .withNewSelector().withMatchLabels(Map.of("app", spec.name())).endSelector()
                .withNewTemplate()
                .withNewMetadata().withLabels(Map.of("app", spec.name())).endMetadata()
                .withSpec(podSpecBuilder.build())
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
