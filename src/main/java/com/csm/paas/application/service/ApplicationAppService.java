package com.csm.paas.application.service;

import com.csm.paas.domain.application.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApplicationAppService {

    private static final Logger logger = LoggerFactory.getLogger(ApplicationAppService.class);

    private final ApplicationRepository repository;
    private final com.csm.paas.domain.network.NetworkRepository networkRepository;

    public ApplicationAppService(ApplicationRepository repository, com.csm.paas.domain.network.NetworkRepository networkRepository) {
        this.repository = repository;
        this.networkRepository = networkRepository;
    }

    public DeploymentId deploy(DeployCommand command) {
        logger.info("Deploying application '{}' in namespace '{}'", command.name(), command.namespace());

        List<ApplicationService> services = new java.util.ArrayList<>();
        for (DeployCommand.ServiceCommand svcCmd : command.services()) {
            List<ContainerSpec> containers = new java.util.ArrayList<>();
            for (DeployCommand.ContainerCommand containerCmd : svcCmd.containers()) {
                ResourcesSpec resourcesSpec = new ResourcesSpec(
                        containerCmd.requestsCpu(),
                        containerCmd.requestsMemory(),
                        containerCmd.limitsCpu(),
                        containerCmd.limitsMemory()
                );

                List<ContainerPort> containerPorts = new java.util.ArrayList<>();
                if (containerCmd.ports() != null && !containerCmd.ports().isEmpty()) {
                    containerPorts = containerCmd.ports().stream()
                            .map(p -> new ContainerPort(p.port(), p.protocol(), p.enableNodePort(), p.nodePort()))
                            .collect(java.util.stream.Collectors.toList());
                } else {
                    containerPorts.add(new ContainerPort(80, "TCP"));
                }

                ScalingPolicy workloadScaling = new ScalingPolicy(
                        containerCmd.replicas() != null ? containerCmd.replicas() : svcCmd.replicas(),
                        containerCmd.maxReplicas() != null ? containerCmd.maxReplicas() : svcCmd.maxReplicas(),
                        containerCmd.targetCpuUtilization() != null ? containerCmd.targetCpuUtilization() : svcCmd.targetCpuUtilization(),
                        containerCmd.targetMemoryUtilization() != null ? containerCmd.targetMemoryUtilization() : svcCmd.targetMemoryUtilization()
                );

                NetworkSpec workloadNetwork = new NetworkSpec(
                        containerCmd.enableService() != null ? containerCmd.enableService() : svcCmd.enableService(),
                        containerCmd.serviceType() != null ? containerCmd.serviceType() : svcCmd.serviceType(),
                        containerCmd.enableIngress() != null ? containerCmd.enableIngress() : svcCmd.enableIngress(),
                        containerCmd.ingressDomain() != null ? containerCmd.ingressDomain() : svcCmd.ingressDomain()
                );

                SchedulingSpec workloadScheduling = new SchedulingSpec(
                        containerCmd.nodeSelector() != null ? containerCmd.nodeSelector() : svcCmd.nodeSelector(),
                        containerCmd.affinityJson() != null ? containerCmd.affinityJson() : svcCmd.affinityJson(),
                        containerCmd.tolerationsJson() != null ? containerCmd.tolerationsJson() : svcCmd.tolerationsJson()
                );

                ContainerSpec containerSpec = new ContainerSpec(
                        containerCmd.name(),
                        containerCmd.image(),
                        containerCmd.imagePullPolicy(),
                        containerCmd.imagePullSecrets(),
                        containerPorts,
                        containerCmd.env(),
                        containerCmd.livenessProbe(),
                        containerCmd.readinessProbe(),
                        resourcesSpec,
                        containerCmd.configMounts(),
                        containerCmd.secretMounts(),
                        containerCmd.replicas() != null ? containerCmd.replicas() : svcCmd.replicas(),
                        workloadScaling,
                        workloadNetwork,
                        workloadScheduling
                );
                containers.add(containerSpec);
            }

            ScalingPolicy scalingPolicy = new ScalingPolicy(svcCmd.replicas(), svcCmd.maxReplicas(), svcCmd.targetCpuUtilization(), svcCmd.targetMemoryUtilization());
            ConfigSpec configSpec = new ConfigSpec(
                    svcCmd.configs(),
                    svcCmd.secrets(),
                    null,
                    null
            );
            NetworkSpec networkSpec = new NetworkSpec(
                    svcCmd.enableService(),
                    svcCmd.serviceType(),
                    svcCmd.enableIngress(),
                    svcCmd.ingressDomain()
            );
            SchedulingSpec schedulingSpec = new SchedulingSpec(svcCmd.nodeSelector(), svcCmd.affinityJson(), svcCmd.tolerationsJson());

            ApplicationService service = ApplicationService.create(
                    svcCmd.name(),
                    svcCmd.version(),
                    svcCmd.description(),
                    svcCmd.replicas(),
                    scalingPolicy,
                    networkSpec,
                    containers,
                    schedulingSpec,
                    configSpec
            );
            services.add(service);
        }

        Application application = Application.create(
                command.name(),
                command.namespace(),
                command.description(),
                services
        );

        repository.save(application);
        logger.info("Application '{}' successfully deployed", command.name());
        return DeploymentId.generate();
    }

    public void scale(String namespace, String name, int replicas) {
        logger.info("Scaling application '{}' in namespace '{}' to {} replicas", name, namespace, replicas);
        Application application = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new ApplicationNotFoundException(name, namespace));
        if (!application.services().isEmpty()) {
            ApplicationService svc = application.services().get(0);
            if (!svc.containers().isEmpty()) {
                ContainerSpec c = svc.containers().get(0);
                ContainerSpec newC = new ContainerSpec(c.name(), c.image(), c.imagePullPolicy(), c.imagePullSecrets(), c.ports(), c.envVars(), c.livenessProbe(), c.readinessProbe(), c.resources(), c.configMounts(), c.secretMounts(), replicas, new ScalingPolicy(replicas, replicas, null, null), c.network(), c.scheduling());
                ApplicationService newSvc = new ApplicationService(svc.name(), svc.version(), svc.description(), replicas, new ScalingPolicy(replicas, replicas, null, null), svc.network(), List.of(newC), svc.scheduling(), svc.config(), svc.status());
                Application newApp = Application.create(application.name(), application.namespace(), application.description(), List.of(newSvc));
                repository.save(newApp);
            }
        }
    }

    public void scaleWorkload(String namespace, String appName, String serviceName, String workloadName, int replicas) {
        repository.scaleWorkload(namespace, appName, serviceName, workloadName, replicas);
    }

    public void updateImage(String namespace, String name, String newImage) {
        logger.info("Updating image for application '{}' in namespace '{}' to '{}'", name, namespace, newImage);
        Application application = repository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new ApplicationNotFoundException(name, namespace));
        if (!application.services().isEmpty()) {
            ApplicationService svc = application.services().get(0);
            if (!svc.containers().isEmpty()) {
                ContainerSpec c = svc.containers().get(0);
                ContainerSpec newC = new ContainerSpec(c.name(), newImage, c.imagePullPolicy(), c.imagePullSecrets(), c.ports(), c.envVars(), c.livenessProbe(), c.readinessProbe(), c.resources(), c.configMounts(), c.secretMounts(), c.replicas(), c.scaling(), c.network(), c.scheduling());
                ApplicationService newSvc = new ApplicationService(svc.name(), svc.version(), svc.description(), svc.replicas(), svc.scaling(), svc.network(), List.of(newC), svc.scheduling(), svc.config(), svc.status());
                Application newApp = Application.create(application.name(), application.namespace(), application.description(), List.of(newSvc));
                repository.save(newApp);
            }
        }
    }

    public void updateWorkloadImage(String namespace, String appName, String serviceName, String workloadName, String image) {
        repository.updateWorkloadImage(namespace, appName, serviceName, workloadName, image);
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
        repository.restart(namespace, name);
    }

    public void restartWorkload(String namespace, String appName, String serviceName, String workloadName) {
        repository.restartWorkload(namespace, appName, serviceName, workloadName);
    }

    public void rollback(String namespace, String name) {
        logger.info("Rolling back application '{}' in namespace '{}'", name, namespace);
        repository.rollback(namespace, name);
    }

    public void rollbackWorkload(String namespace, String appName, String serviceName, String workloadName) {
        repository.rollbackWorkload(namespace, appName, serviceName, workloadName);
    }

    public String getApplicationYaml(String namespace, String name) {
        return repository.getApplicationYaml(namespace, name);
    }

    public String getWorkloadYaml(String namespace, String name, String serviceName, String workloadName) {
        return repository.getWorkloadYaml(namespace, name, serviceName, workloadName);
    }

    public String getApplicationLogs(String namespace, String appName, int tailLines) {
        return repository.getApplicationLogs(namespace, appName, tailLines);
    }

    public boolean isNodePortAvailable(String namespace, int nodePort) {
        return networkRepository.isNodePortAvailable(namespace, nodePort);
    }
}
