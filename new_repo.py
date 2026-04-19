with open('/Users/csm/Desktop/Project/test/backend/src/main/java/com/csm/paas/infrastructure/k8s/repository/K8sApplicationDeploymentRepository.java', 'r') as f:
    content = f.read()

import re

# Instead of complex logic, I'll just write the full file from scratch because it's relatively short and simple to merge.
# Wait, I can just use python to replace the save method, but carefully.

full_code = """package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.application.Application;
import com.csm.paas.domain.application.ApplicationService;
import com.csm.paas.infrastructure.k8s.mapper.DeploymentMapper;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentList;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.networking.v1.IngressBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class K8sApplicationDeploymentRepository implements com.csm.paas.domain.application.ApplicationRepository {

    private static final String LABEL_APP = "paas.csm.com/app";
    private static final String LABEL_SERVICE = "paas.csm.com/service";
    private static final String LABEL_WORKLOAD = "paas.csm.com/workload";

    private static String workloadReleaseName(String appName, String serviceName, String workloadName) {
        return appName + "-" + serviceName + "-" + workloadName;
    }

    private final KubernetesClient client;
    private final DeploymentMapper mapper;

    public K8sApplicationDeploymentRepository(KubernetesClient client, DeploymentMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public void save(Application application) {
        for (ApplicationService service : application.services()) {
            boolean workloadMode = service.containers().stream().anyMatch(c -> c.replicas() != null || c.network() != null || c.scaling() != null || c.scheduling() != null);
            // Workaround: The plan assumes default-container is legacy. But in new code, name is never null. Let's just check if it's not default-container.
            workloadMode = service.containers().stream().anyMatch(c -> c.name() != null && !c.name().equals("default-container"));
            
            if (!workloadMode) {
                saveLegacy(application, service);
            } else {
                saveWorkloadMode(application, service);
            }
        }
    }

    private void saveLegacy(Application application, ApplicationService service) {
        Deployment k8sDeployment = mapper.toK8sDeployment(application, service);
        String releaseName = application.name() + "-" + service.name();
        
        String configMapName = releaseName + "-config";
        String secretName = releaseName + "-secret";
        Map<String, String> labels = Map.of(
            "paas.csm.com/app", application.name(),
            "paas.csm.com/service", service.name()
        );
        
        // 1. Create/Update ConfigMap
        if (service.config() != null && service.config().configs() != null && !service.config().configs().isEmpty()) {
            io.fabric8.kubernetes.api.model.ConfigMap configMap = new io.fabric8.kubernetes.api.model.ConfigMapBuilder()
                    .withNewMetadata()
                    .withName(configMapName)
                    .withNamespace(application.namespace())
                    .withLabels(labels)
                    .endMetadata()
                    .withData(service.config().configs())
                    .build();
            client.configMaps().inNamespace(application.namespace()).resource(configMap).createOrReplace();
            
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
        if (service.config() != null && service.config().secrets() != null && !service.config().secrets().isEmpty()) {
            java.util.Map<String, String> encodedSecrets = new java.util.HashMap<>();
            service.config().secrets().forEach((k, v) -> {
                encodedSecrets.put(k, java.util.Base64.getEncoder().encodeToString(v.getBytes()));
            });
            
            io.fabric8.kubernetes.api.model.Secret secret = new io.fabric8.kubernetes.api.model.SecretBuilder()
                    .withNewMetadata()
                    .withName(secretName)
                    .withNamespace(application.namespace())
                    .withLabels(labels)
                    .endMetadata()
                    .withData(encodedSecrets)
                    .build();
            client.secrets().inNamespace(application.namespace()).resource(secret).createOrReplace();
            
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
        if (podSpec.getVolumes() == null) {
            podSpec.setVolumes(new java.util.ArrayList<>());
        }

        int configVolIndex = 0;
        int secretVolIndex = 0;

        for (int cIdx = 0; cIdx < service.containers().size(); cIdx++) {
            com.csm.paas.domain.application.ContainerSpec cSpec = service.containers().get(cIdx);
            io.fabric8.kubernetes.api.model.Container k8sContainer = podSpec.getContainers().get(cIdx);

            if (k8sContainer.getVolumeMounts() == null) {
                k8sContainer.setVolumeMounts(new java.util.ArrayList<>());
            }

            // 2.1 Add ConfigMounts
            if (cSpec.configMounts() != null) {
                for (com.csm.paas.domain.application.ConfigMount cm : cSpec.configMounts()) {
                    if (cm.configMapName() == null || cm.configMapName().isBlank() || cm.mountPath() == null || cm.mountPath().isBlank()) {
                        continue;
                    }
                    String volName = "config-vol-" + configVolIndex++;
                    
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
                    
                    k8sContainer.getVolumeMounts().add(vmBuilder.build());
                }
            }

            // 2.2 Add SecretMounts
            if (cSpec.secretMounts() != null) {
                for (com.csm.paas.domain.application.SecretMount sm : cSpec.secretMounts()) {
                    if (sm.secretName() == null || sm.secretName().isBlank() || sm.mountPath() == null || sm.mountPath().isBlank()) {
                        continue;
                    }
                    String volName = "secret-vol-" + secretVolIndex++;
                    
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
                    
                    k8sContainer.getVolumeMounts().add(vmBuilder.build());
                }
            }
        }

        // Deploy K8s Deployment
        client.apps().deployments()
                .inNamespace(application.namespace())
                .resource(k8sDeployment)
                .createOrReplace();
                
        // 3.5 Create Service if enabled
        if (service.network() != null && Boolean.TRUE.equals(service.network().enableService())) {
            List<com.csm.paas.domain.application.ContainerPort> allPorts = service.containers().stream().flatMap(c -> c.ports().stream()).collect(Collectors.toList());
            
            boolean legacyNodePort = "NodePort".equals(service.network().serviceType()) 
                    && allPorts.stream().noneMatch(p -> Boolean.TRUE.equals(p.enableNodePort()));

            List<com.csm.paas.domain.application.ContainerPort> nodePorts = allPorts.stream()
                    .filter(p -> Boolean.TRUE.equals(p.enableNodePort()) || legacyNodePort)
                    .collect(Collectors.toList());
                    
            List<com.csm.paas.domain.application.ContainerPort> clusterIpPorts = allPorts.stream()
                    .filter(p -> !nodePorts.contains(p))
                    .collect(Collectors.toList());

            // 1. Create NodePort Service
            if (!nodePorts.isEmpty()) {
                String svcName = clusterIpPorts.isEmpty() ? releaseName : releaseName + "-ext";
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

                Service svc = new ServiceBuilder()
                        .withNewMetadata()
                        .withName(svcName)
                        .withNamespace(application.namespace())
                        .withLabels(labels)
                        .endMetadata()
                        .withNewSpec()
                        .withType("NodePort")
                        .withSelector(Map.of("paas.csm.com/app", application.name(), "paas.csm.com/service", service.name()))
                        .withPorts(sps)
                        .endSpec()
                        .build();

                client.services().inNamespace(application.namespace()).resource(svc).serverSideApply();
            } else {
                client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
            }

            // 2. Create ClusterIP Service
            if (!clusterIpPorts.isEmpty()) {
                String svcName = releaseName;
                List<io.fabric8.kubernetes.api.model.ServicePort> sps = clusterIpPorts.stream()
                        .map(p -> new io.fabric8.kubernetes.api.model.ServicePortBuilder()
                                .withName(p.protocol().toLowerCase() + "-" + p.port())
                                .withPort(p.port())
                                .withTargetPort(new io.fabric8.kubernetes.api.model.IntOrString(p.port()))
                                .withProtocol(p.protocol())
                                .build())
                        .collect(Collectors.toList());

                Service svc = new ServiceBuilder()
                        .withNewMetadata()
                        .withName(svcName)
                        .withNamespace(application.namespace())
                        .withLabels(labels)
                        .endMetadata()
                        .withNewSpec()
                        .withType("ClusterIP")
                        .withSelector(Map.of("paas.csm.com/app", application.name(), "paas.csm.com/service", service.name()))
                        .withPorts(sps)
                        .endSpec()
                        .build();

                client.services().inNamespace(application.namespace()).resource(svc).serverSideApply();
            } else if (!nodePorts.isEmpty()) {
                client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
            } else {
                client.services().inNamespace(application.namespace()).withName(releaseName).delete();
                client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
            }

            // Create Ingress if enabled
            if (Boolean.TRUE.equals(service.network().enableIngress()) && service.network().ingressDomain() != null && !service.network().ingressDomain().isEmpty()) {
                int primaryPort = allPorts.isEmpty() ? 80 : allPorts.get(0).port();
                String targetSvcName = clusterIpPorts.isEmpty() ? releaseName : releaseName;

                Ingress ingress = new IngressBuilder()
                        .withNewMetadata()
                        .withName(releaseName)
                        .withNamespace(application.namespace())
                        .withLabels(labels)
                        .endMetadata()
                        .withNewSpec()
                        .addNewRule()
                        .withHost(service.network().ingressDomain())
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

                client.network().v1().ingresses().inNamespace(application.namespace()).resource(ingress).serverSideApply();
            } else {
                client.network().v1().ingresses().inNamespace(application.namespace()).withName(releaseName).delete();
            }
        } else {
            client.services().inNamespace(application.namespace()).withName(releaseName).delete();
            client.network().v1().ingresses().inNamespace(application.namespace()).withName(releaseName).delete();
        }

        // 4. Create/Update HPA
        if (service.scaling() != null && service.scaling().targetCpuUtilization() != null) {
            io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler hpa = new io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscalerBuilder()
                    .withNewMetadata()
                    .withName(releaseName + "-hpa")
                    .withNamespace(application.namespace())
                    .withLabels(labels)
                    .endMetadata()
                    .withNewSpec()
                    .withNewScaleTargetRef()
                    .withApiVersion("apps/v1")
                    .withKind("Deployment")
                    .withName(releaseName)
                    .endScaleTargetRef()
                    .withMinReplicas(service.scaling().minReplicas())
                    .withMaxReplicas(service.scaling().maxReplicas())
                    .addNewMetric()
                    .withType("Resource")
                    .withNewResource()
                    .withName("cpu")
                    .withNewTarget()
                    .withType("Utilization")
                    .withAverageUtilization(service.scaling().targetCpuUtilization())
                    .endTarget()
                    .endResource()
                    .endMetric()
                    .endSpec()
                    .build();
            client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(application.namespace()).resource(hpa).createOrReplace();
        } else {
            client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(application.namespace()).withName(releaseName + "-hpa").delete();
        }
    }

    private void saveWorkloadMode(Application application, ApplicationService service) {
        String serviceConfigMapName = application.name() + "-" + service.name() + "-config";
        String serviceSecretName = application.name() + "-" + service.name() + "-secret";
        Map<String, String> serviceLabels = Map.of(
            "paas.csm.com/app", application.name(),
            "paas.csm.com/service", service.name()
        );

        // 1. Create/Update ConfigMap
        if (service.config() != null && service.config().configs() != null && !service.config().configs().isEmpty()) {
            io.fabric8.kubernetes.api.model.ConfigMap configMap = new io.fabric8.kubernetes.api.model.ConfigMapBuilder()
                    .withNewMetadata()
                    .withName(serviceConfigMapName)
                    .withNamespace(application.namespace())
                    .withLabels(serviceLabels)
                    .endMetadata()
                    .withData(service.config().configs())
                    .build();
            client.configMaps().inNamespace(application.namespace()).resource(configMap).createOrReplace();
        }

        // 2. Create/Update Secret
        if (service.config() != null && service.config().secrets() != null && !service.config().secrets().isEmpty()) {
            java.util.Map<String, String> encodedSecrets = new java.util.HashMap<>();
            service.config().secrets().forEach((k, v) -> {
                encodedSecrets.put(k, java.util.Base64.getEncoder().encodeToString(v.getBytes()));
            });

            io.fabric8.kubernetes.api.model.Secret secret = new io.fabric8.kubernetes.api.model.SecretBuilder()
                    .withNewMetadata()
                    .withName(serviceSecretName)
                    .withNamespace(application.namespace())
                    .withLabels(serviceLabels)
                    .endMetadata()
                    .withData(encodedSecrets)
                    .build();
            client.secrets().inNamespace(application.namespace()).resource(secret).createOrReplace();
        }

        for (com.csm.paas.domain.application.ContainerSpec workload : service.containers()) {
            Deployment k8sDeployment = mapper.toK8sWorkloadDeployment(application, service, workload);
            io.fabric8.kubernetes.api.model.PodSpec podSpec = k8sDeployment.getSpec().getTemplate().getSpec();
            io.fabric8.kubernetes.api.model.Container k8sContainer = podSpec.getContainers().get(0);

            // Mount ConfigMap
            if (service.config() != null && service.config().configs() != null && !service.config().configs().isEmpty()) {
                if (k8sContainer.getEnvFrom() == null) {
                    k8sContainer.setEnvFrom(new java.util.ArrayList<>());
                }
                k8sContainer.getEnvFrom().add(new io.fabric8.kubernetes.api.model.EnvFromSourceBuilder()
                        .withNewConfigMapRef()
                        .withName(serviceConfigMapName)
                        .endConfigMapRef()
                        .build());
            }

            // Mount Secret
            if (service.config() != null && service.config().secrets() != null && !service.config().secrets().isEmpty()) {
                if (k8sContainer.getEnvFrom() == null) {
                    k8sContainer.setEnvFrom(new java.util.ArrayList<>());
                }
                k8sContainer.getEnvFrom().add(new io.fabric8.kubernetes.api.model.EnvFromSourceBuilder()
                        .withNewSecretRef()
                        .withName(serviceSecretName)
                        .endSecretRef()
                        .build());
            }

            if (podSpec.getVolumes() == null) {
                podSpec.setVolumes(new java.util.ArrayList<>());
            }

            int configVolIndex = 0;
            int secretVolIndex = 0;

            if (k8sContainer.getVolumeMounts() == null) {
                k8sContainer.setVolumeMounts(new java.util.ArrayList<>());
            }

            // Add ConfigMounts
            if (workload.configMounts() != null) {
                for (com.csm.paas.domain.application.ConfigMount cm : workload.configMounts()) {
                    if (cm.configMapName() == null || cm.configMapName().isBlank() || cm.mountPath() == null || cm.mountPath().isBlank()) {
                        continue;
                    }
                    String volName = "config-vol-" + configVolIndex++;
                    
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
                    
                    k8sContainer.getVolumeMounts().add(vmBuilder.build());
                }
            }

            // Add SecretMounts
            if (workload.secretMounts() != null) {
                for (com.csm.paas.domain.application.SecretMount sm : workload.secretMounts()) {
                    if (sm.secretName() == null || sm.secretName().isBlank() || sm.mountPath() == null || sm.mountPath().isBlank()) {
                        continue;
                    }
                    String volName = "secret-vol-" + secretVolIndex++;
                    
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
                    
                    k8sContainer.getVolumeMounts().add(vmBuilder.build());
                }
            }

            // Deploy Workload Deployment
            client.apps().deployments()
                    .inNamespace(application.namespace())
                    .resource(k8sDeployment)
                    .createOrReplace();

            String releaseName = workloadReleaseName(application.name(), service.name(), workload.name());
            Map<String, String> workloadLabels = Map.of(
                "paas.csm.com/app", application.name(),
                "paas.csm.com/service", service.name(),
                "paas.csm.com/workload", workload.name()
            );

            // Create Service if enabled
            if (workload.network() != null && Boolean.TRUE.equals(workload.network().enableService())) {
                List<com.csm.paas.domain.application.ContainerPort> allPorts = workload.ports();
                
                boolean legacyNodePort = "NodePort".equals(workload.network().serviceType()) 
                        && allPorts.stream().noneMatch(p -> Boolean.TRUE.equals(p.enableNodePort()));

                List<com.csm.paas.domain.application.ContainerPort> nodePorts = allPorts.stream()
                        .filter(p -> Boolean.TRUE.equals(p.enableNodePort()) || legacyNodePort)
                        .collect(java.util.stream.Collectors.toList());
                        
                List<com.csm.paas.domain.application.ContainerPort> clusterIpPorts = allPorts.stream()
                        .filter(p -> !nodePorts.contains(p))
                        .collect(java.util.stream.Collectors.toList());

                // NodePort Service
                if (!nodePorts.isEmpty()) {
                    String svcName = clusterIpPorts.isEmpty() ? releaseName : releaseName + "-ext";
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
                            .collect(java.util.stream.Collectors.toList());

                    io.fabric8.kubernetes.api.model.Service svc = new io.fabric8.kubernetes.api.model.ServiceBuilder()
                            .withNewMetadata()
                            .withName(svcName)
                            .withNamespace(application.namespace())
                            .withLabels(workloadLabels)
                            .endMetadata()
                            .withNewSpec()
                            .withType("NodePort")
                            .withSelector(workloadLabels)
                            .withPorts(sps)
                            .endSpec()
                            .build();

                    client.services().inNamespace(application.namespace()).resource(svc).serverSideApply();
                } else {
                    client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
                }

                // ClusterIP Service
                if (!clusterIpPorts.isEmpty()) {
                    String svcName = releaseName;
                    List<io.fabric8.kubernetes.api.model.ServicePort> sps = clusterIpPorts.stream()
                            .map(p -> new io.fabric8.kubernetes.api.model.ServicePortBuilder()
                                    .withName(p.protocol().toLowerCase() + "-" + p.port())
                                    .withPort(p.port())
                                    .withTargetPort(new io.fabric8.kubernetes.api.model.IntOrString(p.port()))
                                    .withProtocol(p.protocol())
                                    .build())
                            .collect(java.util.stream.Collectors.toList());

                    io.fabric8.kubernetes.api.model.Service svc = new io.fabric8.kubernetes.api.model.ServiceBuilder()
                            .withNewMetadata()
                            .withName(svcName)
                            .withNamespace(application.namespace())
                            .withLabels(workloadLabels)
                            .endMetadata()
                            .withNewSpec()
                            .withType("ClusterIP")
                            .withSelector(workloadLabels)
                            .withPorts(sps)
                            .endSpec()
                            .build();

                    client.services().inNamespace(application.namespace()).resource(svc).serverSideApply();
                } else if (!nodePorts.isEmpty()) {
                    client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
                } else {
                    client.services().inNamespace(application.namespace()).withName(releaseName).delete();
                    client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
                }

                // Create Ingress if enabled
                if (Boolean.TRUE.equals(workload.network().enableIngress()) && workload.network().ingressDomain() != null && !workload.network().ingressDomain().isEmpty()) {
                    int primaryPort = allPorts.isEmpty() ? 80 : allPorts.get(0).port();
                    String targetSvcName = clusterIpPorts.isEmpty() ? releaseName : releaseName;

                    io.fabric8.kubernetes.api.model.networking.v1.Ingress ingress = new io.fabric8.kubernetes.api.model.networking.v1.IngressBuilder()
                            .withNewMetadata()
                            .withName(releaseName)
                            .withNamespace(application.namespace())
                            .withLabels(workloadLabels)
                            .endMetadata()
                            .withNewSpec()
                            .addNewRule()
                            .withHost(workload.network().ingressDomain())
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

                    client.network().v1().ingresses().inNamespace(application.namespace()).resource(ingress).serverSideApply();
                } else {
                    client.network().v1().ingresses().inNamespace(application.namespace()).withName(releaseName).delete();
                }
            } else {
                client.services().inNamespace(application.namespace()).withName(releaseName).delete();
                client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
                client.network().v1().ingresses().inNamespace(application.namespace()).withName(releaseName).delete();
            }

            // Create/Update HPA
            if (workload.scaling() != null && workload.scaling().targetCpuUtilization() != null) {
                io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler hpa = new io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscalerBuilder()
                        .withNewMetadata()
                        .withName(releaseName + "-hpa")
                        .withNamespace(application.namespace())
                        .withLabels(workloadLabels)
                        .endMetadata()
                        .withNewSpec()
                        .withNewScaleTargetRef()
                        .withApiVersion("apps/v1")
                        .withKind("Deployment")
                        .withName(releaseName)
                        .endScaleTargetRef()
                        .withMinReplicas(workload.scaling().minReplicas())
                        .withMaxReplicas(workload.scaling().maxReplicas())
                        .addNewMetric()
                        .withType("Resource")
                        .withNewResource()
                        .withName("cpu")
                        .withNewTarget()
                        .withType("Utilization")
                        .withAverageUtilization(workload.scaling().targetCpuUtilization())
                        .endTarget()
                        .endResource()
                        .endMetric()
                        .endSpec()
                        .build();
                client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(application.namespace()).resource(hpa).createOrReplace();
            } else {
                client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(application.namespace()).withName(releaseName + "-hpa").delete();
            }
        }

        // Clean up removed workloads
        var existing = client.apps().deployments().inNamespace(application.namespace())
            .withLabels(Map.of("paas.csm.com/app", application.name(), "paas.csm.com/service", service.name()))
            .list()
            .getItems()
            .stream()
            .filter(d -> d.getMetadata().getLabels() != null && d.getMetadata().getLabels().containsKey("paas.csm.com/workload"))
            .collect(java.util.stream.Collectors.toList());

        java.util.Set<String> expectedWorkloads = service.containers().stream().map(com.csm.paas.domain.application.ContainerSpec::name).collect(java.util.stream.Collectors.toSet());

        for (Deployment d : existing) {
            String wName = d.getMetadata().getLabels().get("paas.csm.com/workload");
            if (!expectedWorkloads.contains(wName)) {
                String releaseName = workloadReleaseName(application.name(), service.name(), wName);
                client.apps().deployments().inNamespace(application.namespace()).withName(releaseName).delete();
                client.services().inNamespace(application.namespace()).withName(releaseName).delete();
                client.services().inNamespace(application.namespace()).withName(releaseName + "-ext").delete();
                client.network().v1().ingresses().inNamespace(application.namespace()).withName(releaseName).delete();
                client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(application.namespace()).withName(releaseName + "-hpa").delete();
            }
        }
    }

    @Override
    public Optional<Application> findByNameAndNamespace(String name, String namespace) {
        DeploymentList deployments = client.apps().deployments()
                .inNamespace(namespace)
                .withLabel("paas.csm.com/app", name)
                .list();

        if (deployments.getItems().isEmpty()) {
            return Optional.empty();
        }

        Map<String, List<Deployment>> svcDeploymentsMap = new HashMap<>();
        for (Deployment d : deployments.getItems()) {
            var labels = d.getMetadata().getLabels();
            if (labels == null) continue;
            String svc = labels.get("paas.csm.com/service");
            if (svc == null) continue;
            svcDeploymentsMap.computeIfAbsent(svc, k -> new ArrayList<>()).add(d);
        }

        List<ApplicationService> services = new ArrayList<>();
        for (Map.Entry<String, List<Deployment>> entry : svcDeploymentsMap.entrySet()) {
            String svcName = entry.getKey();
            List<Deployment> svcDeployments = entry.getValue();
            
            boolean isWorkloadMode = svcDeployments.stream()
                    .anyMatch(d -> d.getMetadata().getLabels().containsKey("paas.csm.com/workload"));
                    
            if (isWorkloadMode) {
                List<com.csm.paas.domain.application.ContainerSpec> containers = svcDeployments.stream()
                        .filter(d -> d.getMetadata().getLabels().containsKey("paas.csm.com/workload"))
                        .map(mapper::toWorkloadContainerSpec)
                        .collect(Collectors.toList());
                
                services.add(ApplicationService.restore(
                        svcName, "1.0", "", 1,
                        new com.csm.paas.domain.application.ScalingPolicy(1, 1, null, null),
                        new com.csm.paas.domain.application.NetworkSpec(false, "ClusterIP", false, null),
                        containers,
                        new com.csm.paas.domain.application.SchedulingSpec(Map.of(), "", ""),
                        null,
                        com.csm.paas.domain.application.DeploymentStatus.RUNNING
                ));
            } else {
                if (!svcDeployments.isEmpty()) {
                    services.add(mapper.toApplicationService(svcDeployments.get(0)));
                }
            }
        }

        return Optional.of(Application.restore(name, namespace, "", services));
    }

    @Override
    public List<Application> findByNamespace(String namespace) {
        DeploymentList deployments = client.apps().deployments()
                .inNamespace(namespace)
                .withLabel("managed-by", "paas-platform")
                .list();

        Map<String, Map<String, List<Deployment>>> appServiceDeployments = new HashMap<>();
        for (Deployment d : deployments.getItems()) {
            var labels = d.getMetadata().getLabels();
            if (labels == null) continue;
            String app = labels.get("paas.csm.com/app");
            String svc = labels.get("paas.csm.com/service");
            if (app == null || svc == null) continue;
            appServiceDeployments.computeIfAbsent(app, k -> new HashMap<>())
                .computeIfAbsent(svc, k -> new ArrayList<>())
                .add(d);
        }

        List<Application> apps = new ArrayList<>();
        for (Map.Entry<String, Map<String, List<Deployment>>> appEntry : appServiceDeployments.entrySet()) {
            String appName = appEntry.getKey();
            List<ApplicationService> services = new ArrayList<>();
            
            for (Map.Entry<String, List<Deployment>> svcEntry : appEntry.getValue().entrySet()) {
                String svcName = svcEntry.getKey();
                List<Deployment> svcDeployments = svcEntry.getValue();
                
                boolean isWorkloadMode = svcDeployments.stream()
                        .anyMatch(d -> d.getMetadata().getLabels().containsKey("paas.csm.com/workload"));
                        
                if (isWorkloadMode) {
                    List<com.csm.paas.domain.application.ContainerSpec> containers = svcDeployments.stream()
                            .filter(d -> d.getMetadata().getLabels().containsKey("paas.csm.com/workload"))
                            .map(mapper::toWorkloadContainerSpec)
                            .collect(Collectors.toList());
                    
                    services.add(ApplicationService.restore(
                            svcName, "1.0", "", 1,
                            new com.csm.paas.domain.application.ScalingPolicy(1, 1, null, null),
                            new com.csm.paas.domain.application.NetworkSpec(false, "ClusterIP", false, null),
                            containers,
                            new com.csm.paas.domain.application.SchedulingSpec(Map.of(), "", ""),
                            null,
                            com.csm.paas.domain.application.DeploymentStatus.RUNNING
                    ));
                } else {
                    if (!svcDeployments.isEmpty()) {
                        services.add(mapper.toApplicationService(svcDeployments.get(0)));
                    }
                }
            }
            apps.add(Application.restore(appName, namespace, "", services));
        }
        return apps;
    }

    @Override
    public void delete(String name, String namespace) {
        Map<String, String> labels = Map.of("paas.csm.com/app", name);
        
        client.apps().deployments().inNamespace(namespace).withLabels(labels).delete();
        client.configMaps().inNamespace(namespace).withLabels(labels).delete();
        client.secrets().inNamespace(namespace).withLabels(labels).delete();
        client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(namespace).withLabels(labels).delete();
        client.services().inNamespace(namespace).withLabels(labels).delete();
        client.network().v1().ingresses().inNamespace(namespace).withLabels(labels).delete();
    }
}
"""

with open('/Users/csm/Desktop/Project/test/backend/src/main/java/com/csm/paas/infrastructure/k8s/repository/K8sApplicationDeploymentRepository.java', 'w') as f:
    f.write(full_code)

