package com.csm.paas.infrastructure.k8s.mapper;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.csm.paas.domain.application.*;
import com.csm.paas.domain.application.ContainerPort;
import io.fabric8.kubernetes.api.model.Affinity;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.ContainerBuilder;
import io.fabric8.kubernetes.api.model.ContainerPortBuilder;
import io.fabric8.kubernetes.api.model.EnvVar;
import io.fabric8.kubernetes.api.model.PodSpecBuilder;
import io.fabric8.kubernetes.api.model.Quantity;
import io.fabric8.kubernetes.api.model.ResourceRequirementsBuilder;
import io.fabric8.kubernetes.api.model.Toleration;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DeploymentMapper {

    private static final String LABEL_DEPLOYMENT_ID = "paas.deployment.id";
    private static final String LABEL_MANAGED_BY = "managed-by";
    private static final String VALUE_MANAGED_BY = "paas-platform";
    private static final String LABEL_APP = "app";
    private static final String ANNOTATION_MAX_REPLICAS = "paas.deployment.maxReplicas";

    private final ObjectMapper objectMapper;

    public DeploymentMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Deployment toK8sDeployment(ApplicationDeployment domain) {
        Map<String, String> labels = new HashMap<>();
        labels.put(LABEL_DEPLOYMENT_ID, domain.id().value());
        labels.put(LABEL_MANAGED_BY, VALUE_MANAGED_BY);
        labels.put(LABEL_APP, domain.name());

        Map<String, String> annotations = new HashMap<>();
        annotations.put(ANNOTATION_MAX_REPLICAS, String.valueOf(domain.scaling().maxReplicas()));

        List<EnvVar> envVars = domain.container().envVars().entrySet().stream()
                .map(e -> new EnvVar(e.getKey(), e.getValue(), null))
                .collect(Collectors.toList());

        List<io.fabric8.kubernetes.api.model.ContainerPort> k8sPorts = domain.container().ports().stream()
                .map(p -> new ContainerPortBuilder()
                        .withContainerPort(p.port())
                        .withProtocol(p.protocol())
                        .build())
                .collect(Collectors.toList());

        ContainerBuilder containerBuilder = new ContainerBuilder()
                .withName(domain.name())
                .withImage(domain.container().image())
                .withPorts(k8sPorts)
                .withEnv(envVars);

        ResourcesSpec resources = domain.container().resources();
        if (resources != null) {
            Map<String, Quantity> requests = new HashMap<>();
            Map<String, Quantity> limits = new HashMap<>();

            if (resources.requestsCpu() != null && !resources.requestsCpu().isBlank()) {
                requests.put("cpu", new Quantity(resources.requestsCpu()));
            }
            if (resources.requestsMemory() != null && !resources.requestsMemory().isBlank()) {
                requests.put("memory", new Quantity(resources.requestsMemory()));
            }
            if (resources.limitsCpu() != null && !resources.limitsCpu().isBlank()) {
                limits.put("cpu", new Quantity(resources.limitsCpu()));
            }
            if (resources.limitsMemory() != null && !resources.limitsMemory().isBlank()) {
                limits.put("memory", new Quantity(resources.limitsMemory()));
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
        }

        if (domain.container().livenessProbe() != null) {
            containerBuilder.withNewLivenessProbe()
                .withNewHttpGet()
                    .withPath(domain.container().livenessProbe().path())
                    .withNewPort(domain.container().livenessProbe().port())
                .endHttpGet()
                .withInitialDelaySeconds(domain.container().livenessProbe().initialDelaySeconds())
                .withPeriodSeconds(domain.container().livenessProbe().periodSeconds())
                .endLivenessProbe();
        }
        if (domain.container().readinessProbe() != null) {
            containerBuilder.withNewReadinessProbe()
                .withNewHttpGet()
                    .withPath(domain.container().readinessProbe().path())
                    .withNewPort(domain.container().readinessProbe().port())
                .endHttpGet()
                .withInitialDelaySeconds(domain.container().readinessProbe().initialDelaySeconds())
                .withPeriodSeconds(domain.container().readinessProbe().periodSeconds())
                .endReadinessProbe();
        }

        Container container = containerBuilder.build();
        PodSpecBuilder podSpecBuilder = new PodSpecBuilder().withContainers(container);

        if (domain.scheduling() != null) {
            podSpecBuilder.withNodeSelector(domain.scheduling().nodeSelector());

            if (domain.scheduling().affinityJson() != null && !domain.scheduling().affinityJson().isBlank()) {
                try {
                    podSpecBuilder.withAffinity(objectMapper.readValue(domain.scheduling().affinityJson(), Affinity.class));
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid affinityJson", e);
                }
            }
            if (domain.scheduling().tolerationsJson() != null && !domain.scheduling().tolerationsJson().isBlank()) {
                try {
                    List<Toleration> tolerations = objectMapper.readValue(domain.scheduling().tolerationsJson(), new TypeReference<List<Toleration>>() {});
                    podSpecBuilder.withTolerations(tolerations);
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid tolerationsJson", e);
                }
            }
        }

        return new DeploymentBuilder()
                .withNewMetadata()
                .withName(domain.name())
                .withNamespace(domain.namespace())
                .withLabels(labels)
                .withAnnotations(annotations)
                .endMetadata()
                .withNewSpec()
                .withReplicas(domain.scaling().minReplicas())
                .withNewSelector()
                .withMatchLabels(Map.of(LABEL_APP, domain.name()))
                .endSelector()
                .withNewTemplate()
                .withNewMetadata()
                .withLabels(labels)
                .endMetadata()
                .withSpec(podSpecBuilder.build())
                .endTemplate()
                .endSpec()
                .build();
    }

    public ApplicationDeployment toDomain(Deployment k8sDeployment) {
        Map<String, String> labels = k8sDeployment.getMetadata().getLabels();
        if (labels == null || !labels.containsKey(LABEL_DEPLOYMENT_ID)) {
            throw new IllegalStateException("Deployment ID label is missing in K8s resource");
        }

        DeploymentId id = new DeploymentId(labels.get(LABEL_DEPLOYMENT_ID));
        String name = k8sDeployment.getMetadata().getName();
        String namespace = k8sDeployment.getMetadata().getNamespace();

        Container k8sContainer = k8sDeployment.getSpec().getTemplate().getSpec().getContainers().get(0);

        List<ContainerPort> domainPorts = new java.util.ArrayList<>();
        if (k8sContainer.getPorts() != null) {
            domainPorts = k8sContainer.getPorts().stream()
                    .map(p -> new ContainerPort(p.getContainerPort(), p.getProtocol() != null ? p.getProtocol() : "TCP", null))
                    .collect(Collectors.toList());
        }
        Map<String, String> envVars = new HashMap<>();
        if (k8sContainer.getEnv() != null) {
            k8sContainer.getEnv().forEach(env -> envVars.put(env.getName(), env.getValue()));
        }
        ContainerSpec containerSpec = new ContainerSpec(k8sContainer.getImage(), domainPorts, envVars);

        int replicas = k8sDeployment.getSpec().getReplicas() != null ? k8sDeployment.getSpec().getReplicas() : 1;
        Map<String, String> annotations = k8sDeployment.getMetadata().getAnnotations();
        int maxReplicas = replicas;
        if (annotations != null && annotations.containsKey(ANNOTATION_MAX_REPLICAS)) {
            try {
                maxReplicas = Integer.parseInt(annotations.get(ANNOTATION_MAX_REPLICAS));
            } catch (NumberFormatException ignored) {}
        }
        ScalingPolicy scalingPolicy = new ScalingPolicy(replicas, Math.max(maxReplicas, replicas));

        DeploymentStatus status = DeploymentStatus.PENDING;
        io.fabric8.kubernetes.api.model.apps.DeploymentStatus k8sStatus = k8sDeployment.getStatus();
        if (k8sStatus != null) {
            Integer availableReplicas = k8sStatus.getAvailableReplicas();
            if (availableReplicas != null && availableReplicas > 0) {
                status = DeploymentStatus.RUNNING;
            } else if (k8sStatus.getUnavailableReplicas() != null && k8sStatus.getUnavailableReplicas() > 0) {
                status = DeploymentStatus.FAILED;
            }
        }

        return ApplicationDeployment.restore(id, name, namespace, containerSpec, scalingPolicy, status);
    }
}
