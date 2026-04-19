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

        io.fabric8.kubernetes.api.model.PodSpec podSpec = k8sDeployment.getSpec().getTemplate().getSpec();
        io.fabric8.kubernetes.api.model.Container mainContainer = podSpec.getContainers().get(0);
        
        if (podSpec.getVolumes() == null) {
            podSpec.setVolumes(new java.util.ArrayList<>());
        }
        if (mainContainer.getVolumeMounts() == null) {
            mainContainer.setVolumeMounts(new java.util.ArrayList<>());
        }
        
        // 2.1 Add ConfigMounts
        if (deployment.config() != null && deployment.config().configMounts() != null) {
            int i = 0;
            for (com.csm.paas.domain.application.ConfigMount cm : deployment.config().configMounts()) {
                if (cm.configMapName() == null || cm.configMapName().isBlank() || cm.mountPath() == null || cm.mountPath().isBlank()) {
                    continue; // Skip invalid mounts
                }
                String volName = "config-vol-" + i++;
                
                io.fabric8.kubernetes.api.model.ConfigMapVolumeSourceBuilder cmVolBuilder = new io.fabric8.kubernetes.api.model.ConfigMapVolumeSourceBuilder()
                        .withName(cm.configMapName());
                if (cm.defaultMode() != null) {
                    cmVolBuilder.withDefaultMode(cm.defaultMode());
                }
                if (cm.subPath() && cm.key() != null && !cm.key().isBlank()) {
                    cmVolBuilder.withItems(new io.fabric8.kubernetes.api.model.KeyToPathBuilder().withKey(cm.key()).withPath(cm.key()).build());
                }
                
                podSpec.getVolumes().add(new io.fabric8.kubernetes.api.model.VolumeBuilder()
                        .withName(volName)
                        .withConfigMap(cmVolBuilder.build())
                        .build());
                        
                io.fabric8.kubernetes.api.model.VolumeMountBuilder vmBuilder = new io.fabric8.kubernetes.api.model.VolumeMountBuilder()
                        .withName(volName);
                        
                if (cm.subPath() && cm.key() != null && !cm.key().isBlank()) {
                    // When using subPath, mountPath should be the full file path.
                    // e.g. if mountPath is /etc/nginx/conf.d, we need to append the key to make it /etc/nginx/conf.d/key
                    // If the user already provided the full path, we don't append.
                    String finalMountPath = cm.mountPath();
                    if (finalMountPath.endsWith("/")) {
                        finalMountPath += cm.key();
                    } else if (!finalMountPath.endsWith("/" + cm.key())) {
                        finalMountPath += "/" + cm.key();
                    }
                    
                    vmBuilder.withMountPath(finalMountPath)
                             .withSubPath(cm.key());
                } else {
                    vmBuilder.withMountPath(cm.mountPath());
                }
                
                mainContainer.getVolumeMounts().add(vmBuilder.build());
            }
        }
        
        // 2.2 Add SecretMounts
        if (deployment.config() != null && deployment.config().secretMounts() != null) {
            int i = 0;
            for (com.csm.paas.domain.application.SecretMount sm : deployment.config().secretMounts()) {
                if (sm.secretName() == null || sm.secretName().isBlank() || sm.mountPath() == null || sm.mountPath().isBlank()) {
                    continue; // Skip invalid mounts
                }
                String volName = "secret-vol-" + i++;
                
                io.fabric8.kubernetes.api.model.SecretVolumeSourceBuilder sVolBuilder = new io.fabric8.kubernetes.api.model.SecretVolumeSourceBuilder()
                        .withSecretName(sm.secretName());
                if (sm.defaultMode() != null) {
                    sVolBuilder.withDefaultMode(sm.defaultMode());
                }
                if (sm.subPath() && sm.key() != null && !sm.key().isBlank()) {
                    sVolBuilder.withItems(new io.fabric8.kubernetes.api.model.KeyToPathBuilder().withKey(sm.key()).withPath(sm.key()).build());
                }
                
                podSpec.getVolumes().add(new io.fabric8.kubernetes.api.model.VolumeBuilder()
                        .withName(volName)
                        .withSecret(sVolBuilder.build())
                        .build());
                        
                io.fabric8.kubernetes.api.model.VolumeMountBuilder vmBuilder = new io.fabric8.kubernetes.api.model.VolumeMountBuilder()
                        .withName(volName);
                        
                if (sm.subPath() && sm.key() != null && !sm.key().isBlank()) {
                    String finalMountPath = sm.mountPath();
                    if (finalMountPath.endsWith("/")) {
                        finalMountPath += sm.key();
                    } else if (!finalMountPath.endsWith("/" + sm.key())) {
                        finalMountPath += "/" + sm.key();
                    }
                    
                    vmBuilder.withMountPath(finalMountPath)
                             .withSubPath(sm.key());
                } else {
                    vmBuilder.withMountPath(sm.mountPath());
                }
                
                mainContainer.getVolumeMounts().add(vmBuilder.build());
            }
        }

        // Deploy K8s Deployment
        client.apps().deployments()
                .inNamespace(deployment.namespace())
                .resource(k8sDeployment)
                .createOrReplace();
                
        // 3.5 Create Service if enabled
        if (deployment.network() != null && Boolean.TRUE.equals(deployment.network().enableService())) {
            List<com.csm.paas.domain.application.ContainerPort> allPorts = deployment.container().ports();
            
            // For backward compatibility: if serviceType is NodePort and NO port explicitly enabled NodePort
            boolean legacyNodePort = "NodePort".equals(deployment.network().serviceType()) 
                    && allPorts.stream().noneMatch(p -> Boolean.TRUE.equals(p.enableNodePort()));

            List<com.csm.paas.domain.application.ContainerPort> nodePorts = allPorts.stream()
                    .filter(p -> Boolean.TRUE.equals(p.enableNodePort()) || legacyNodePort)
                    .collect(Collectors.toList());
                    
            List<com.csm.paas.domain.application.ContainerPort> clusterIpPorts = allPorts.stream()
                    .filter(p -> !nodePorts.contains(p))
                    .collect(Collectors.toList());

            // 1. Create NodePort Service
            if (!nodePorts.isEmpty()) {
                String svcName = clusterIpPorts.isEmpty() ? deployment.name() : deployment.name() + "-ext";
                List<io.fabric8.kubernetes.api.model.ServicePort> sps = nodePorts.stream()
                        .map(p -> {
                            io.fabric8.kubernetes.api.model.ServicePortBuilder builder = new io.fabric8.kubernetes.api.model.ServicePortBuilder()
                                    .withName(p.protocol().toLowerCase() + "-" + p.port())
                                    .withPort(p.port())
                                    .withTargetPort(new io.fabric8.kubernetes.api.model.IntOrString(p.port()))
                                    .withProtocol(p.protocol());
                            if (p.nodePort() != null) {
                                builder.withNodePort(p.nodePort());
                            }
                            return builder.build();
                        })
                        .collect(Collectors.toList());

                Service service = new ServiceBuilder()
                        .withNewMetadata()
                        .withName(svcName)
                        .withNamespace(deployment.namespace())
                        .withLabels(labels)
                        .endMetadata()
                        .withNewSpec()
                        .withType("NodePort")
                        .withSelector(java.util.Map.of("app", deployment.name()))
                        .withPorts(sps)
                        .endSpec()
                        .build();

                client.services().inNamespace(deployment.namespace()).resource(service).serverSideApply();
            } else {
                client.services().inNamespace(deployment.namespace()).withName(deployment.name() + "-ext").delete();
            }

            // 2. Create ClusterIP Service
            if (!clusterIpPorts.isEmpty()) {
                String svcName = deployment.name();
                List<io.fabric8.kubernetes.api.model.ServicePort> sps = clusterIpPorts.stream()
                        .map(p -> new io.fabric8.kubernetes.api.model.ServicePortBuilder()
                                .withName(p.protocol().toLowerCase() + "-" + p.port())
                                .withPort(p.port())
                                .withTargetPort(new io.fabric8.kubernetes.api.model.IntOrString(p.port()))
                                .withProtocol(p.protocol())
                                .build())
                        .collect(Collectors.toList());

                Service service = new ServiceBuilder()
                        .withNewMetadata()
                        .withName(svcName)
                        .withNamespace(deployment.namespace())
                        .withLabels(labels)
                        .endMetadata()
                        .withNewSpec()
                        .withType("ClusterIP")
                        .withSelector(java.util.Map.of("app", deployment.name()))
                        .withPorts(sps)
                        .endSpec()
                        .build();

                client.services().inNamespace(deployment.namespace()).resource(service).serverSideApply();
            } else if (!nodePorts.isEmpty()) {
                // If clusterIpPorts is empty, the primary service `deployment.name()` is used for NodePort.
                // Ensure no stale -ext service exists
                client.services().inNamespace(deployment.namespace()).withName(deployment.name() + "-ext").delete();
            } else {
                // Should not happen, but clean up just in case
                client.services().inNamespace(deployment.namespace()).withName(deployment.name()).delete();
                client.services().inNamespace(deployment.namespace()).withName(deployment.name() + "-ext").delete();
            }

            // Create Ingress if enabled (only if Service is also enabled)
            if (Boolean.TRUE.equals(deployment.network().enableIngress()) && deployment.network().ingressDomain() != null && !deployment.network().ingressDomain().isEmpty()) {
                int primaryPort = deployment.container().ports().isEmpty() ? 80 : deployment.container().ports().get(0).port();
                String targetSvcName = clusterIpPorts.isEmpty() ? deployment.name() : deployment.name(); // Should point to ClusterIP if it exists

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
                        .withName(targetSvcName)
                        .withNewPort().withNumber(primaryPort).endPort()
                        .endService()
                        .endBackend()
                        .endPath()
                        .endHttp()
                        .endRule()
                        .endSpec()
                        .build();

                client.network().v1().ingresses().inNamespace(deployment.namespace()).resource(ingress).serverSideApply();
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

            client.services()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name() + "-ext")
                    .delete();
            
            client.network().v1().ingresses()
                    .inNamespace(deployment.namespace())
                    .withName(deployment.name())
                    .delete();
        });
    }
}
