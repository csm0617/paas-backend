package com.csm.paas.infrastructure.k8s.repository;


import com.csm.paas.infrastructure.k8s.mapper.DeploymentMapper;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentList;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.networking.v1.IngressBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class K8sApplicationDeploymentRepository implements com.csm.paas.domain.application.ApplicationDeploymentRepository {

    private final KubernetesClient client;
    private final DeploymentMapper mapper;

    public K8sApplicationDeploymentRepository(KubernetesClient client, DeploymentMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public void save(com.csm.paas.domain.application.ApplicationDeployment deployment) {
        Deployment k8sDeployment = mapper.toK8sDeployment(deployment);
        
        String configMapName = deployment.name() + "-config";
        String secretName = deployment.name() + "-secret";
        Map<String, String> labels = Map.of("app", deployment.name());
        
        // 1. Create/Update ConfigMap
        if (deployment.config() != null && deployment.config().configs() != null && !deployment.config().configs().isEmpty()) {
            io.fabric8.kubernetes.api.model.ConfigMap configMap = new io.fabric8.kubernetes.api.model.ConfigMapBuilder()
                    .withNewMetadata()
                    .withName(configMapName)
                    .withNamespace(deployment.namespace())
                    .withLabels(labels)
                    .endMetadata()
                    .withData(deployment.config().configs())
                    .build();
            client.configMaps().inNamespace(deployment.namespace()).resource(configMap).createOrReplace();
            
            io.fabric8.kubernetes.api.model.Container container = k8sDeployment.getSpec().getTemplate().getSpec().getContainers().get(0);
            if (container.getEnvFrom() == null) {
                container.setEnvFrom(new java.util.ArrayList<>());
            }
            container.getEnvFrom().add(new io.fabric8.kubernetes.api.model.EnvFromSourceBuilder()
                    .withNewConfigMapRef()
                    .withName(configMapName)
                    .endConfigMapRef()
                    .build());
        }
        
        // 2. Create/Update Secret
        if (deployment.config() != null && deployment.config().secrets() != null && !deployment.config().secrets().isEmpty()) {
            // Encode secrets in base64
            java.util.Map<String, String> encodedSecrets = new java.util.HashMap<>();
            deployment.config().secrets().forEach((k, v) -> {
                encodedSecrets.put(k, java.util.Base64.getEncoder().encodeToString(v.getBytes()));
            });
            
            io.fabric8.kubernetes.api.model.Secret secret = new io.fabric8.kubernetes.api.model.SecretBuilder()
                    .withNewMetadata()
                    .withName(secretName)
                    .withNamespace(deployment.namespace())
                    .withLabels(labels)
                    .endMetadata()
                    .withData(encodedSecrets)
                    .build();
            client.secrets().inNamespace(deployment.namespace()).resource(secret).createOrReplace();
            
            io.fabric8.kubernetes.api.model.Container container = k8sDeployment.getSpec().getTemplate().getSpec().getContainers().get(0);
            if (container.getEnvFrom() == null) {
                container.setEnvFrom(new java.util.ArrayList<>());
            }
            container.getEnvFrom().add(new io.fabric8.kubernetes.api.model.EnvFromSourceBuilder()
                    .withNewSecretRef()
                    .withName(secretName)
                    .endSecretRef()
                    .build());
        }

        // Deploy K8s Deployment
        client.apps().deployments()
                .inNamespace(deployment.namespace())
                .resource(k8sDeployment)
                .createOrReplace();
                
        // 3.5 Create Service if enabled
        if (deployment.network() != null && Boolean.TRUE.equals(deployment.network().enableService())) {
            String svcType = (deployment.network().serviceType() != null && !deployment.network().serviceType().isEmpty()) 
                ? deployment.network().serviceType() : "ClusterIP";

            List<io.fabric8.kubernetes.api.model.ServicePort> servicePorts = deployment.container().ports().stream()
                    .map(p -> {
                        io.fabric8.kubernetes.api.model.ServicePortBuilder builder = new io.fabric8.kubernetes.api.model.ServicePortBuilder()
                                .withName(p.protocol().toLowerCase() + "-" + p.port())
                                .withPort(p.port())
                                .withTargetPort(new io.fabric8.kubernetes.api.model.IntOrString(p.port()))
                                .withProtocol(p.protocol());
                        if ("NodePort".equals(deployment.network().serviceType()) && p.nodePort() != null) {
                            builder.withNodePort(p.nodePort());
                        }
                        return builder.build();
                    })
                    .collect(Collectors.toList());

            Service service = new ServiceBuilder()
                    .withNewMetadata()
                    .withName(deployment.name())
                    .withNamespace(deployment.namespace())
                    .withLabels(labels)
                    .endMetadata()
                    .withNewSpec()
                    .withType(svcType)
                    .withSelector(java.util.Map.of("app", deployment.name()))
                    .withPorts(servicePorts)
                    .endSpec()
                    .build();

            Service existingService = client.services().inNamespace(deployment.namespace()).withName(deployment.name()).get();
            if (existingService != null) {
                service.getSpec().setClusterIP(existingService.getSpec().getClusterIP());
                if (existingService.getSpec().getClusterIPs() != null) {
                    service.getSpec().setClusterIPs(existingService.getSpec().getClusterIPs());
                }
                service.getMetadata().setResourceVersion(existingService.getMetadata().getResourceVersion());
            }
            client.services().inNamespace(deployment.namespace()).resource(service).createOrReplace();

            // Create Ingress if enabled (only if Service is also enabled)
            if (Boolean.TRUE.equals(deployment.network().enableIngress()) && deployment.network().ingressDomain() != null && !deployment.network().ingressDomain().isEmpty()) {
                int primaryPort = deployment.container().ports().isEmpty() ? 80 : deployment.container().ports().get(0).port();
                Ingress ingress = new IngressBuilder()
                        .withNewMetadata()
                        .withName(deployment.name())
                        .withNamespace(deployment.namespace())
                        .withLabels(labels)
                        .endMetadata()
                        .withNewSpec()
                        .addNewRule()
                        .withHost(deployment.network().ingressDomain())
                        .withNewHttp()
                        .addNewPath()
                        .withPath("/")
                        .withPathType("Prefix")
                        .withNewBackend()
                        .withNewService()
                        .withName(deployment.name())
                        .withNewPort().withNumber(primaryPort).endPort()
                        .endService()
                        .endBackend()
                        .endPath()
                        .endHttp()
                        .endRule()
                        .endSpec()
                        .build();

                client.network().v1().ingresses().inNamespace(deployment.namespace()).resource(ingress).createOrReplace();
            } else {
                // Delete ingress if it exists but is no longer enabled
                client.network().v1().ingresses().inNamespace(deployment.namespace()).withName(deployment.name()).delete();
            }
        } else {
            // Delete service and ingress if service is no longer enabled
            client.services().inNamespace(deployment.namespace()).withName(deployment.name()).delete();
            client.network().v1().ingresses().inNamespace(deployment.namespace()).withName(deployment.name()).delete();
        }

        // 4. Create/Update HPA
        if (deployment.scaling().targetCpuUtilization() != null) {
            io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler hpa = new io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscalerBuilder()
                    .withNewMetadata()
                    .withName(deployment.name() + "-hpa")
                    .withNamespace(deployment.namespace())
                    .withLabels(labels)
                    .endMetadata()
                    .withNewSpec()
                    .withNewScaleTargetRef()
                    .withApiVersion("apps/v1")
                    .withKind("Deployment")
                    .withName(deployment.name())
                    .endScaleTargetRef()
                    .withMinReplicas(deployment.scaling().minReplicas())
                    .withMaxReplicas(deployment.scaling().maxReplicas())
                    .addNewMetric()
                    .withType("Resource")
                    .withNewResource()
                    .withName("cpu")
                    .withNewTarget()
                    .withType("Utilization")
                    .withAverageUtilization(deployment.scaling().targetCpuUtilization())
                    .endTarget()
                    .endResource()
                    .endMetric()
                    .endSpec()
                    .build();
            client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(deployment.namespace()).resource(hpa).createOrReplace();
        }
    }

    @Override
    public Optional<com.csm.paas.domain.application.ApplicationDeployment> findById(com.csm.paas.domain.application.DeploymentId id) {
        DeploymentList deployments = client.apps().deployments()
                .inAnyNamespace()
                .withLabel("paas.deployment.id", id.value())
                .list();

        if (deployments.getItems().isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(mapper.toDomain(deployments.getItems().get(0)));
    }
    
    @Override
    public Optional<com.csm.paas.domain.application.ApplicationDeployment> findByNameAndNamespace(String name, String namespace) {
        Deployment deployment = client.apps().deployments()
                .inNamespace(namespace)
                .withName(name)
                .get();
                
        if (deployment == null) {
            return Optional.empty();
        }
        
        return Optional.of(mapper.toDomain(deployment));
    }

    @Override
    public List<com.csm.paas.domain.application.ApplicationDeployment> findByNamespace(String namespace) {
        DeploymentList deployments = client.apps().deployments()
                .inNamespace(namespace)
                .withLabel("managed-by", "paas-platform")
                .list();

        return deployments.getItems().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void delete(com.csm.paas.domain.application.DeploymentId id) {
        findById(id).ifPresent(deployment -> {
            client.apps().deployments()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name())
                    .delete();
            
            client.configMaps()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name() + "-config")
                    .delete();
            
            client.secrets()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name() + "-secret")
                    .delete();
                    
            client.autoscaling().v2().horizontalPodAutoscalers()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name() + "-hpa")
                    .delete();
            
            client.services()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name())
                    .delete();
            
            client.network().v1().ingresses()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name())
                    .delete();
        });
    }
}
