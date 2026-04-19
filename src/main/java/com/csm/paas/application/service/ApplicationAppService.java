package com.csm.paas.application.service;

import com.csm.paas.domain.application.*;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodList;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ApplicationAppService {

    private static final Logger logger = LoggerFactory.getLogger(ApplicationAppService.class);

    private final ApplicationRepository repository;
    private final KubernetesClient kubernetesClient;

    public ApplicationAppService(ApplicationRepository repository, KubernetesClient kubernetesClient) {
        this.repository = repository;
        this.kubernetesClient = kubernetesClient;
    }

    public DeploymentId deploy(DeployCommand command) {
        logger.info("Deploying application '{}' in namespace '{}'", command.name(), command.namespace());
        
        List<ContainerPort> containerPorts = new java.util.ArrayList<>();
        if (command.ports() != null && !command.ports().isEmpty()) {
            containerPorts = command.ports().stream()
                .map(p -> new ContainerPort(p.port(), p.protocol(), p.enableNodePort(), p.nodePort()))
                .collect(java.util.stream.Collectors.toList());
        } else if (command.port() > 0) {
            containerPorts.add(new ContainerPort(command.port(), "TCP", false, null));
        } else {
            containerPorts.add(new ContainerPort(80, "TCP", false, null));
        }

        ResourcesSpec resourcesSpec = new ResourcesSpec(
                command.requestsCpu(),
                command.requestsMemory(),
                command.limitsCpu(),
                command.limitsMemory()
        );

        ScalingPolicy workloadScaling = new ScalingPolicy(
                command.replicas() != null ? command.replicas() : 1,
                command.maxReplicas() != null ? command.maxReplicas() : 1,
                command.targetCpuUtilization(),
                command.targetMemoryUtilization()
        );

        NetworkSpec workloadNetwork = new NetworkSpec(
                command.enableService() != null ? command.enableService() : false,
                command.serviceType() != null ? command.serviceType() : "ClusterIP",
                command.enableIngress() != null ? command.enableIngress() : false,
                command.ingressDomain() != null ? command.ingressDomain() : ""
        );

        SchedulingSpec workloadScheduling = new SchedulingSpec(
                command.nodeSelector(),
                command.affinityJson(),
                command.tolerationsJson()
        );

        ContainerSpec containerSpec = new ContainerSpec(
                command.name() != null ? command.name() : "default-container",
                command.image(),
                containerPorts,
                command.env(),
                command.livenessProbe(),
                command.readinessProbe(),
                resourcesSpec,
                command.configMounts(),
                command.secretMounts(),
                command.replicas() != null ? command.replicas() : 1,
                workloadScaling,
                workloadNetwork,
                workloadScheduling
        );

        ConfigSpec configSpec = new ConfigSpec(
                command.configs(), 
                command.secrets(),
                command.configMounts(),
                command.secretMounts()
        );
        
        ApplicationService service = ApplicationService.create(
                "web", "1.0", "", 1,
                workloadScaling, workloadNetwork,
                List.of(containerSpec), workloadScheduling, configSpec
        );
        
        Application application = Application.create(
                command.name(),
                command.namespace(),
                "",
                List.of(service)
        );
        
        repository.save(application);
        logger.info("Application '{}' successfully deployed", command.name());
        return DeploymentId.generate();
    }

    public void scale(String namespace, String name, int replicas) {
        logger.info("Scaling application '{}' in namespace '{}' to {} replicas", name, namespace, replicas);
        Application application = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new RuntimeException("Application not found"));
        // scale legacy single-container
        if (!application.services().isEmpty()) {
            ApplicationService svc = application.services().get(0);
            if (!svc.containers().isEmpty()) {
                ContainerSpec c = svc.containers().get(0);
                ContainerSpec newC = new ContainerSpec(c.name(), c.image(), c.ports(), c.envVars(), c.livenessProbe(), c.readinessProbe(), c.resources(), c.configMounts(), c.secretMounts(), replicas, new ScalingPolicy(replicas, replicas, null, null), c.network(), c.scheduling());
                ApplicationService newSvc = new ApplicationService(svc.name(), svc.version(), svc.description(), replicas, new ScalingPolicy(replicas, replicas, null, null), svc.network(), List.of(newC), svc.scheduling(), svc.config(), svc.status());
                Application newApp = new Application(application.name(), application.namespace(), application.description(), List.of(newSvc));
                repository.save(newApp);
            }
        }
    }

    public void scaleWorkload(String namespace, String appName, String serviceName, String workloadName, int replicas) {
        String releaseName = appName + "-" + serviceName + "-" + workloadName;
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(releaseName).scale(replicas);
    }

    public void updateImage(String namespace, String name, String newImage) {
        logger.info("Updating image for application '{}' in namespace '{}' to '{}'", name, namespace, newImage);
        Application application = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new RuntimeException("Application not found"));
        // update legacy
        if (!application.services().isEmpty()) {
            ApplicationService svc = application.services().get(0);
            if (!svc.containers().isEmpty()) {
                ContainerSpec c = svc.containers().get(0);
                ContainerSpec newC = new ContainerSpec(c.name(), newImage, c.ports(), c.envVars(), c.livenessProbe(), c.readinessProbe(), c.resources(), c.configMounts(), c.secretMounts(), c.replicas(), c.scaling(), c.network(), c.scheduling());
                ApplicationService newSvc = new ApplicationService(svc.name(), svc.version(), svc.description(), svc.replicas(), svc.scaling(), svc.network(), List.of(newC), svc.scheduling(), svc.config(), svc.status());
                Application newApp = new Application(application.name(), application.namespace(), application.description(), List.of(newSvc));
                repository.save(newApp);
            }
        }
    }

    public void updateWorkloadImage(String namespace, String appName, String serviceName, String workloadName, String image) {
        String releaseName = appName + "-" + serviceName + "-" + workloadName;
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(releaseName).rolling().updateImage(Map.of(workloadName, image));
    }

    public void delete(String namespace, String name) {
        logger.info("Deleting application '{}' in namespace '{}'", name, namespace);
        repository.delete(name, namespace);
    }

    public void stop(String namespace, String name) {
        scale(namespace, name, 0);
    }

    public void start(String namespace, String name) {
        scale(namespace, name, 1);
    }

    public void restart(String namespace, String name) {
        logger.info("Restarting application '{}' in namespace '{}'", name, namespace);
        kubernetesClient.apps().deployments().inNamespace(namespace).withLabel("paas.csm.com/app", name).rolling().restart();
    }

    public void restartWorkload(String namespace, String appName, String serviceName, String workloadName) {
        String releaseName = appName + "-" + serviceName + "-" + workloadName;
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(releaseName).rolling().restart();
    }

    public void rollback(String namespace, String name) {
        logger.info("Rolling back application '{}' in namespace '{}'", name, namespace);
        kubernetesClient.apps().deployments().inNamespace(namespace).withLabel("paas.csm.com/app", name).rolling().undo();
    }

    public void rollbackWorkload(String namespace, String appName, String serviceName, String workloadName) {
        String releaseName = appName + "-" + serviceName + "-" + workloadName;
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(releaseName).rolling().undo();
    }
    
    public String getApplicationYaml(String namespace, String name) {
        StringBuilder sb = new StringBuilder();

        var deployments = kubernetesClient.apps().deployments().inNamespace(namespace).withLabel("paas.csm.com/app", name).list();
        deployments.getItems().forEach(deployment -> {
            sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(deployment)).append("---\n");
        });

        var configMaps = kubernetesClient.configMaps().inNamespace(namespace).withLabel("paas.csm.com/app", name).list();
        configMaps.getItems().forEach(cm -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(cm)).append("---\n"));

        var secrets = kubernetesClient.secrets().inNamespace(namespace).withLabel("paas.csm.com/app", name).list();
        secrets.getItems().forEach(s -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(s)).append("---\n"));

        var services = kubernetesClient.services().inNamespace(namespace).withLabel("paas.csm.com/app", name).list();
        services.getItems().forEach(s -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(s)).append("---\n"));

        var ingresses = kubernetesClient.network().v1().ingresses().inNamespace(namespace).withLabel("paas.csm.com/app", name).list();
        ingresses.getItems().forEach(i -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(i)).append("---\n"));

        if (sb.length() == 0) {
            throw new RuntimeException("Application not found");
        }

        return sb.toString();
    }

    public String getWorkloadYaml(String namespace, String name, String serviceName, String workloadName) {
        var labels = Map.of("paas.csm.com/app", name, "paas.csm.com/service", serviceName, "paas.csm.com/workload", workloadName);
        StringBuilder sb = new StringBuilder();
        kubernetesClient.apps().deployments().inNamespace(namespace).withLabels(labels).list().getItems()
            .forEach(d -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(d)).append("---\n"));
        kubernetesClient.services().inNamespace(namespace).withLabels(labels).list().getItems()
            .forEach(s -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(s)).append("---\n"));
        kubernetesClient.network().v1().ingresses().inNamespace(namespace).withLabels(labels).list().getItems()
            .forEach(i -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(i)).append("---\n"));
        kubernetesClient.autoscaling().v2().horizontalPodAutoscalers().inNamespace(namespace).withLabels(labels).list().getItems()
            .forEach(h -> sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(h)).append("---\n"));
        if (sb.length() == 0) throw new RuntimeException("Application not found");
        return sb.toString();
    }
    
    public String getApplicationLogs(String namespace, String appName, int tailLines) {
        PodList pods = kubernetesClient.pods().inNamespace(namespace).withLabel("paas.csm.com/app", appName).list();
        if (pods.getItems().isEmpty()) {
            throw new RuntimeException("No pods found for application");
        }
        
        Pod firstPod = pods.getItems().get(0);
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .withName(firstPod.getMetadata().getName())
                .tailingLines(tailLines)
                .getLog();
    }

    public boolean isNodePortAvailable(int nodePort) {
        java.util.List<io.fabric8.kubernetes.api.model.Service> services = kubernetesClient.services().inAnyNamespace().list().getItems();
        for (io.fabric8.kubernetes.api.model.Service svc : services) {
            if (svc.getSpec() != null && svc.getSpec().getPorts() != null) {
                for (io.fabric8.kubernetes.api.model.ServicePort port : svc.getSpec().getPorts()) {
                    if (port.getNodePort() != null && port.getNodePort() == nodePort) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
