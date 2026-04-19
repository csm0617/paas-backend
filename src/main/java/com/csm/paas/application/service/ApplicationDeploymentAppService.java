package com.csm.paas.application.service;

import com.csm.paas.domain.application.ApplicationDeployment;
import com.csm.paas.domain.application.ApplicationDeploymentRepository;
import com.csm.paas.domain.application.ConfigSpec;
import com.csm.paas.domain.application.ContainerPort;
import com.csm.paas.domain.application.ContainerSpec;
import com.csm.paas.domain.application.DeploymentId;
import com.csm.paas.domain.application.ProbeSpec;
import com.csm.paas.domain.application.ResourcesSpec;
import com.csm.paas.domain.application.SchedulingSpec;
import com.csm.paas.domain.application.ScalingPolicy;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodList;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ApplicationDeploymentAppService {

    private static final Logger logger = LoggerFactory.getLogger(ApplicationDeploymentAppService.class);

    private final ApplicationDeploymentRepository repository;
    private final KubernetesClient kubernetesClient;

    public ApplicationDeploymentAppService(ApplicationDeploymentRepository repository, KubernetesClient kubernetesClient) {
        this.repository = repository;
        this.kubernetesClient = kubernetesClient;
    }

    public DeploymentId deploy(DeployCommand command) {
        logger.info("Deploying application '{}' in namespace '{}' with image '{}'", command.name(), command.namespace(), command.image());
        ResourcesSpec resourcesSpec = new ResourcesSpec(
                command.requestsCpu(),
                command.requestsMemory(),
                command.limitsCpu(),
                command.limitsMemory()
        );
        SchedulingSpec schedulingSpec = new SchedulingSpec(command.nodeSelector(), command.affinityJson(), command.tolerationsJson());
        java.util.List<ContainerPort> containerPorts = new java.util.ArrayList<>();
        if (command.ports() != null && !command.ports().isEmpty()) {
            containerPorts = command.ports().stream()
                .map(p -> new ContainerPort(p.port(), p.protocol(), p.enableNodePort(), p.nodePort()))
                .collect(java.util.stream.Collectors.toList());
        } else if (command.port() > 0) {
            // Fallback to legacy single port format if the new list format isn't provided
            containerPorts.add(new ContainerPort(command.port(), "TCP"));
        } else {
            // Default fallback
            containerPorts.add(new ContainerPort(80, "TCP"));
        }

        ContainerSpec containerSpec = new ContainerSpec(
                command.image(),
                containerPorts,
                command.env(),
                command.livenessProbe(),
                command.readinessProbe(),
                resourcesSpec
        );
        ScalingPolicy scalingPolicy = new ScalingPolicy(command.replicas(), command.maxReplicas(), command.targetCpuUtilization(), command.targetMemoryUtilization());
        ConfigSpec configSpec = new ConfigSpec(
                command.configs(), 
                command.secrets(),
                command.configMounts(),
                command.secretMounts()
        );
        com.csm.paas.domain.application.NetworkSpec networkSpec = new com.csm.paas.domain.application.NetworkSpec(
                command.enableService(),
                command.serviceType(),
                command.enableIngress(),
                command.ingressDomain()
        );
        
        ApplicationDeployment deployment = ApplicationDeployment.create(
                command.name(),
                command.namespace(),
                containerSpec,
                scalingPolicy,
                configSpec,
                networkSpec,
                schedulingSpec
        );
        
        repository.save(deployment);
        logger.info("Application '{}' successfully deployed with ID '{}'", command.name(), deployment.id().value());
        return deployment.id();
    }

    public void scale(String namespace, String name, int replicas) {
        logger.info("Scaling application '{}' in namespace '{}' to {} replicas", name, namespace, replicas);
        ApplicationDeployment deployment = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new ApplicationNotFoundException(name, namespace));
                
        deployment.scaleTo(replicas);
        repository.save(deployment);
        logger.info("Application '{}' successfully scaled", name);
    }

    public void updateImage(String namespace, String name, String newImage) {
        logger.info("Updating image for application '{}' in namespace '{}' to '{}'", name, namespace, newImage);
        ApplicationDeployment deployment = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new ApplicationNotFoundException(name, namespace));
                
        deployment.updateImage(newImage);
        repository.save(deployment);
        logger.info("Image for application '{}' successfully updated", name);
    }

    public void delete(String namespace, String name) {
        logger.info("Deleting application '{}' in namespace '{}'", name, namespace);
        ApplicationDeployment deployment = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new ApplicationNotFoundException(name, namespace));
                
        repository.delete(deployment.id());
        logger.info("Application '{}' successfully deleted", name);
    }

    public void stop(String namespace, String name) {
        logger.info("Stopping application '{}' in namespace '{}'", name, namespace);
        ApplicationDeployment deployment = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new ApplicationNotFoundException(name, namespace));
                
        deployment.stop();
        repository.save(deployment);
        logger.info("Application '{}' successfully stopped", name);
    }

    public void start(String namespace, String name) {
        logger.info("Starting application '{}' in namespace '{}'", name, namespace);
        ApplicationDeployment deployment = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new ApplicationNotFoundException(name, namespace));
                
        deployment.start();
        repository.save(deployment);
        logger.info("Application '{}' successfully started", name);
    }

    public void restart(String namespace, String name) {
        logger.info("Restarting application '{}' in namespace '{}'", name, namespace);
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(name).rolling().restart();
        logger.info("Application '{}' restart initiated", name);
    }

    public void rollback(String namespace, String name) {
        logger.info("Rolling back application '{}' in namespace '{}'", name, namespace);
        kubernetesClient.apps().deployments().inNamespace(namespace).withName(name).rolling().undo();
        logger.info("Application '{}' rollback initiated", name);
    }
    
    public String getApplicationYaml(String namespace, String name) {
        StringBuilder sb = new StringBuilder();

        var deployment = kubernetesClient.apps().deployments().inNamespace(namespace).withName(name).get();
        if (deployment != null) {
            sb.append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(deployment));
        }

        var configMap = kubernetesClient.configMaps().inNamespace(namespace).withName(name + "-config").get();
        if (configMap != null) {
            sb.append("---\n").append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(configMap));
        }

        var secret = kubernetesClient.secrets().inNamespace(namespace).withName(name + "-secret").get();
        if (secret != null) {
            sb.append("---\n").append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(secret));
        }

        var service = kubernetesClient.services().inNamespace(namespace).withName(name).get();
        if (service != null) {
            sb.append("---\n").append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(service));
        }

        var ingress = kubernetesClient.network().v1().ingresses().inNamespace(namespace).withName(name).get();
        if (ingress != null) {
            sb.append("---\n").append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(ingress));
        }

        var hpa = kubernetesClient.autoscaling().v2().horizontalPodAutoscalers().inNamespace(namespace).withName(name).get();
        if (hpa != null) {
            sb.append("---\n").append(io.fabric8.kubernetes.client.utils.Serialization.asYaml(hpa));
        }

        if (sb.length() == 0) {
            throw new ApplicationNotFoundException(name, namespace);
        }

        return sb.toString();
    }
    
    public String getApplicationLogs(String namespace, String appName, int tailLines) {
        PodList pods = kubernetesClient.pods().inNamespace(namespace).withLabel("app", appName).list();
        if (pods.getItems().isEmpty()) {
            throw new ApplicationNotFoundException("No pods found for application: " + appName, namespace);
        }
        
        Pod firstPod = pods.getItems().get(0);
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .withName(firstPod.getMetadata().getName())
                .tailingLines(tailLines)
                .getLog();
    }

    public boolean isNodePortAvailable(int nodePort) {
        // Query all services across all namespaces to check if the port is in use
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
