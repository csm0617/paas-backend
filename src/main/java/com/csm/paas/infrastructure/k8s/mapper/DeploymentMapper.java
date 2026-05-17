package com.csm.paas.infrastructure.k8s.mapper;


import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.csm.paas.domain.application.*;
import com.csm.paas.domain.application.ContainerPort;
import io.fabric8.kubernetes.api.model.LocalObjectReference;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DeploymentMapper {

    private static final Logger log = LoggerFactory.getLogger(DeploymentMapper.class);

    private static final String LABEL_DEPLOYMENT_ID = "paas.deployment.id";
    private static final String LABEL_MANAGED_BY = "managed-by";
    private static final String VALUE_MANAGED_BY = "paas-platform";
    private static final String LABEL_APP = "app";
    private static final String ANNOTATION_MAX_REPLICAS = "paas.deployment.maxReplicas";

    private final ObjectMapper objectMapper;

    public DeploymentMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Deployment toK8sDeployment(Application app, ApplicationService service) {
        Map<String, String> labels = new HashMap<>();
        labels.put("paas.csm.com/app", app.name());
        labels.put("paas.csm.com/service", service.name());
        labels.put(LABEL_MANAGED_BY, VALUE_MANAGED_BY);
        labels.put(LABEL_APP, app.name());

        Map<String, String> annotations = new HashMap<>();
        if (service.scaling() != null) {
            annotations.put(ANNOTATION_MAX_REPLICAS, String.valueOf(service.scaling().maxReplicas()));
        }

        List<Container> k8sContainers = service.containers().stream().map(this::buildK8sContainer).collect(Collectors.toList());

        PodSpecBuilder podSpecBuilder = new PodSpecBuilder().withContainers(k8sContainers);

        // For legacy toK8sDeployment, we can aggregate imagePullSecrets from all containers
        List<LocalObjectReference> allPullSecrets = service.containers().stream()
                .filter(c -> c.imagePullSecrets() != null)
                .flatMap(c -> c.imagePullSecrets().stream())
                .distinct()
                .map(LocalObjectReference::new)
                .collect(Collectors.toList());
        if (!allPullSecrets.isEmpty()) {
            podSpecBuilder.withImagePullSecrets(allPullSecrets);
        }

        if (service.scheduling() != null) {
            podSpecBuilder.withNodeSelector(service.scheduling().nodeSelector());

            if (service.scheduling().affinityJson() != null && !service.scheduling().affinityJson().isBlank()) {
                try {
                    podSpecBuilder.withAffinity(objectMapper.readValue(service.scheduling().affinityJson(), Affinity.class));
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid affinityJson", e);
                }
            }
            if (service.scheduling().tolerationsJson() != null && !service.scheduling().tolerationsJson().isBlank()) {
                try {
                    List<Toleration> tolerations = objectMapper.readValue(service.scheduling().tolerationsJson(), new TypeReference<List<Toleration>>() {});
                    podSpecBuilder.withTolerations(tolerations);
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid tolerationsJson", e);
                }
            }
        }
        
        int minReplicas = service.scaling() != null ? service.scaling().minReplicas() : service.replicas();

        return new DeploymentBuilder()
                .withNewMetadata()
                .withName(app.name() + "-" + service.name())
                .withNamespace(app.namespace())
                .withLabels(labels)
                .withAnnotations(annotations)
                .endMetadata()
                .withNewSpec()
                .withReplicas(minReplicas)
                .withNewSelector()
                .withMatchLabels(Map.of("paas.csm.com/app", app.name(), "paas.csm.com/service", service.name()))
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

    
    private Container buildK8sContainer(ContainerSpec cSpec) {
        List<EnvVar> envVars = new java.util.ArrayList<>();
        if (cSpec.envVars() != null) {
            envVars = cSpec.envVars().entrySet().stream()
                .map(e -> new EnvVar(e.getKey(), e.getValue(), null))
                .collect(Collectors.toList());
        }

        List<io.fabric8.kubernetes.api.model.ContainerPort> k8sPorts = new java.util.ArrayList<>();
        if (cSpec.ports() != null) {
            k8sPorts = cSpec.ports().stream()
                .map(p -> new ContainerPortBuilder()
                        .withContainerPort(p.port())
                        .withProtocol(p.protocol())
                        .build())
                .collect(Collectors.toList());
        }

        // container name must be stable and match UI container/workload name
        String containerName = cSpec.name() != null ? cSpec.name().replaceAll("[^a-zA-Z0-9-]", "-").toLowerCase() : cSpec.image().replaceAll("[^a-zA-Z0-9-]", "-").toLowerCase();

        ContainerBuilder containerBuilder = new ContainerBuilder()
                .withName(containerName)
                .withImage(cSpec.image())
                .withImagePullPolicy(cSpec.imagePullPolicy() != null && !cSpec.imagePullPolicy().isBlank() ? cSpec.imagePullPolicy() : "Always")
                .withPorts(k8sPorts)
                .withEnv(envVars);

        ResourcesSpec resources = cSpec.resources();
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

        if (cSpec.livenessProbe() != null) {
            containerBuilder.withNewLivenessProbe()
                .withNewHttpGet()
                    .withPath(cSpec.livenessProbe().path())
                    .withNewPort(cSpec.livenessProbe().port())
                .endHttpGet()
                .withInitialDelaySeconds(cSpec.livenessProbe().initialDelaySeconds())
                .withPeriodSeconds(cSpec.livenessProbe().periodSeconds())
                .endLivenessProbe();
        }
        if (cSpec.readinessProbe() != null) {
            containerBuilder.withNewReadinessProbe()
                .withNewHttpGet()
                    .withPath(cSpec.readinessProbe().path())
                    .withNewPort(cSpec.readinessProbe().port())
                .endHttpGet()
                .withInitialDelaySeconds(cSpec.readinessProbe().initialDelaySeconds())
                .withPeriodSeconds(cSpec.readinessProbe().periodSeconds())
                .endReadinessProbe();
        }
        return containerBuilder.build();
    }


    public Deployment toK8sWorkloadDeployment(Application app, ApplicationService service, ContainerSpec workload) {
        Map<String, String> labels = new HashMap<>();
        labels.put("paas.csm.com/app", app.name());
        labels.put("paas.csm.com/service", service.name());
        labels.put("paas.csm.com/workload", workload.name());
        labels.put(LABEL_MANAGED_BY, VALUE_MANAGED_BY);
        labels.put(LABEL_APP, app.name());

        Map<String, String> annotations = new HashMap<>();
        if (workload.scaling() != null) {
            annotations.put(ANNOTATION_MAX_REPLICAS, String.valueOf(workload.scaling().maxReplicas()));
        }

        Container k8sContainer = buildK8sContainer(workload);
        PodSpecBuilder podSpecBuilder = new PodSpecBuilder().withContainers(List.of(k8sContainer));

        if (workload.imagePullSecrets() != null && !workload.imagePullSecrets().isEmpty()) {
            List<LocalObjectReference> pullSecrets = workload.imagePullSecrets().stream()
                    .map(LocalObjectReference::new)
                    .collect(Collectors.toList());
            podSpecBuilder.withImagePullSecrets(pullSecrets);
        }

        if (workload.scheduling() != null) {
            if (workload.scheduling().nodeSelector() != null && !workload.scheduling().nodeSelector().isEmpty()) {
                podSpecBuilder.withNodeSelector(workload.scheduling().nodeSelector());
            }
            if (workload.scheduling().affinityJson() != null && !workload.scheduling().affinityJson().isBlank()) {
                try {
                    podSpecBuilder.withAffinity(objectMapper.readValue(workload.scheduling().affinityJson(), Affinity.class));
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid affinityJson", e);
                }
            }
            if (workload.scheduling().tolerationsJson() != null && !workload.scheduling().tolerationsJson().isBlank()) {
                try {
                    List<Toleration> tolerations = objectMapper.readValue(workload.scheduling().tolerationsJson(), new TypeReference<List<Toleration>>() {});
                    podSpecBuilder.withTolerations(tolerations);
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid tolerationsJson", e);
                }
            }
        }

        int replicas = workload.replicas() != null ? workload.replicas() : 1;

        return new DeploymentBuilder()
                .withNewMetadata()
                .withName(app.name() + "-" + service.name() + "-" + workload.name())
                .withNamespace(app.namespace())
                .withLabels(labels)
                .withAnnotations(annotations)
                .endMetadata()
                .withNewSpec()
                .withReplicas(replicas)
                .withNewSelector()
                .withMatchLabels(Map.of(
                        "paas.csm.com/app", app.name(),
                        "paas.csm.com/service", service.name(),
                        "paas.csm.com/workload", workload.name()
                ))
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

    public ApplicationService toApplicationService(Deployment k8sDeployment) {
        Map<String, String> labels = k8sDeployment.getMetadata().getLabels();
        if (labels == null || !labels.containsKey("paas.csm.com/service")) {
            throw new IllegalStateException("Service label is missing in K8s resource");
        }

        String serviceName = labels.get("paas.csm.com/service");

        final List<String> finalImagePullSecrets;
        if (k8sDeployment.getSpec().getTemplate().getSpec().getImagePullSecrets() != null) {
            finalImagePullSecrets = k8sDeployment.getSpec().getTemplate().getSpec().getImagePullSecrets().stream()
                    .map(LocalObjectReference::getName)
                    .collect(Collectors.toList());
        } else {
            finalImagePullSecrets = new java.util.ArrayList<>();
        }

        List<ContainerSpec> containerSpecs = k8sDeployment.getSpec().getTemplate().getSpec().getContainers().stream().map(k8sContainer -> {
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
            return new ContainerSpec(k8sContainer.getName(), k8sContainer.getImage(), k8sContainer.getImagePullPolicy(), finalImagePullSecrets, domainPorts, envVars, null, null, new ResourcesSpec(null, null, null, null), List.of(), List.of(), 1, new ScalingPolicy(1, 1), new NetworkSpec(false, "ClusterIP", false, null), new SchedulingSpec(Map.of(), "", ""));
        }).collect(Collectors.toList());

        int replicas = k8sDeployment.getSpec().getReplicas() != null ? k8sDeployment.getSpec().getReplicas() : 1;
        Map<String, String> annotations = k8sDeployment.getMetadata().getAnnotations();
        int maxReplicas = replicas;
        if (annotations != null && annotations.containsKey(ANNOTATION_MAX_REPLICAS)) {
            try {
                maxReplicas = Integer.parseInt(annotations.get(ANNOTATION_MAX_REPLICAS));
            } catch (NumberFormatException e) {
                log.debug("解析 maxReplicas 注解失败: {}", annotations.get(ANNOTATION_MAX_REPLICAS), e);
            }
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

        return ApplicationService.restore(serviceName, "1.0", "", replicas, scalingPolicy, null, containerSpecs, null, null, status);
    }

    public ContainerSpec toWorkloadContainerSpec(Deployment d) {
        var tpl = d.getSpec().getTemplate();
        var podSpec = tpl.getSpec();
        var k8sContainer = podSpec.getContainers().get(0);

        String workloadName = d.getMetadata().getLabels().get("paas.csm.com/workload");
        int replicas = d.getSpec().getReplicas() != null ? d.getSpec().getReplicas() : 1;

        List<ContainerPort> ports = new java.util.ArrayList<>();
        if (k8sContainer.getPorts() != null) {
            ports = k8sContainer.getPorts().stream()
                    .map(p -> new ContainerPort(p.getContainerPort(), p.getProtocol() != null ? p.getProtocol() : "TCP", null))
                    .collect(Collectors.toList());
        }

        Map<String, String> env = new java.util.HashMap<>();
        if (k8sContainer.getEnv() != null) {
            k8sContainer.getEnv().forEach(e -> env.put(e.getName(), e.getValue()));
        }

        List<String> imagePullSecrets = new java.util.ArrayList<>();
        if (podSpec.getImagePullSecrets() != null) {
            imagePullSecrets = podSpec.getImagePullSecrets().stream()
                    .map(LocalObjectReference::getName)
                    .collect(Collectors.toList());
        }

        return new ContainerSpec(
                workloadName,
                k8sContainer.getImage(),
                k8sContainer.getImagePullPolicy(),
                imagePullSecrets,
                ports,
                env,
                k8sContainer.getLivenessProbe() != null ? new ProbeSpec("/", 80, 0, 10) : null,
                k8sContainer.getReadinessProbe() != null ? new ProbeSpec("/", 80, 0, 10) : null,
                new ResourcesSpec(null, null, null, null),
                List.of(),
                List.of(),
                replicas,
                new ScalingPolicy(replicas, replicas, null, null),
                new NetworkSpec(false, "ClusterIP", false, null),
                new SchedulingSpec(Map.of(), "", "")
        );
    }
}
