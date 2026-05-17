package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.application.Application;
import com.csm.paas.domain.application.ApplicationService;
import com.csm.paas.domain.application.ContainerPort;
import com.csm.paas.domain.application.ContainerSpec;
import com.csm.paas.domain.application.NetworkSpec;
import com.csm.paas.domain.application.ScalingPolicy;
import com.csm.paas.infrastructure.k8s.manager.K8sHPAManager;
import com.csm.paas.infrastructure.k8s.manager.K8sIngressManager;
import com.csm.paas.infrastructure.k8s.manager.K8sServiceManager;
import com.csm.paas.infrastructure.k8s.manager.K8sVolumeManager;
import com.csm.paas.infrastructure.k8s.mapper.DeploymentMapper;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodList;
import io.fabric8.kubernetes.api.model.PodSpec;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class K8sApplicationDeploymentRepository implements com.csm.paas.domain.application.ApplicationRepository {

    private static final Logger log = LoggerFactory.getLogger(K8sApplicationDeploymentRepository.class);

    private static final String LABEL_APP = "paas.csm.com/app";
    private static final String LABEL_SERVICE = "paas.csm.com/service";
    private static final String LABEL_WORKLOAD = "paas.csm.com/workload";

    private final KubernetesClient client;
    private final K8sVolumeManager volumeManager;
    private final K8sServiceManager serviceManager;
    private final K8sIngressManager ingressManager;
    private final K8sHPAManager hpaManager;
    private final K8sResourceQueryHelper queryHelper;

    public K8sApplicationDeploymentRepository(KubernetesClient client,
                                              DeploymentMapper mapper,
                                              K8sVolumeManager volumeManager,
                                              K8sServiceManager serviceManager,
                                              K8sIngressManager ingressManager,
                                              K8sHPAManager hpaManager) {
        this.client = client;
        this.volumeManager = volumeManager;
        this.serviceManager = serviceManager;
        this.ingressManager = ingressManager;
        this.hpaManager = hpaManager;
        this.queryHelper = new K8sResourceQueryHelper(client, mapper);
    }

    @Override
    public void save(Application application) {
        for (ApplicationService service : application.services()) {
            boolean workloadMode = service.containers().stream()
                    .anyMatch(c -> c.replicas() != null || c.network() != null
                            || c.scaling() != null || c.scheduling() != null);
            workloadMode = service.containers().stream()
                    .anyMatch(c -> c.name() != null && !c.name().equals("default-container"));

            if (!workloadMode) {
                saveLegacy(application, service);
            } else {
                saveWorkloadMode(application, service);
            }
        }
    }

    private void saveLegacy(Application application, ApplicationService service) {
        Deployment k8sDeployment = queryHelper.getMapper().toK8sDeployment(application, service);
        String releaseName = application.name() + "-" + service.name();
        Map<String, String> labels = Map.of(LABEL_APP, application.name(), LABEL_SERVICE, service.name());
        List<ContainerPort> allPorts = service.containers().stream()
                .flatMap(c -> c.ports().stream()).collect(Collectors.toList());

        deployWorkload(application, service, releaseName, labels, k8sDeployment,
                service.network(), service.scaling(), allPorts, service.containers());
    }

    private void saveWorkloadMode(Application application, ApplicationService service) {
        for (ContainerSpec workload : service.containers()) {
            Deployment k8sDeployment = queryHelper.getMapper().toK8sWorkloadDeployment(application, service, workload);
            String releaseName = workloadReleaseName(application.name(), service.name(), workload.name());
            Map<String, String> labels = Map.of(
                    LABEL_APP, application.name(),
                    LABEL_SERVICE, service.name(),
                    LABEL_WORKLOAD, workload.name());

            deployWorkload(application, service, releaseName, labels, k8sDeployment,
                    workload.network(), workload.scaling(), workload.ports(), List.of(workload));
        }
        cleanupStaleWorkloads(application, service);
    }

    private void deployWorkload(Application application, ApplicationService service,
                                String releaseName, Map<String, String> labels,
                                Deployment k8sDeployment, NetworkSpec network,
                                ScalingPolicy scaling, List<ContainerPort> allPorts,
                                List<ContainerSpec> containerSpecs) {
        String serviceReleaseName = application.name() + "-" + service.name();
        Map<String, String> serviceLabels = Map.of(LABEL_APP, application.name(), LABEL_SERVICE, service.name());
        String configMapName = serviceReleaseName + "-config";
        String secretName = serviceReleaseName + "-secret";

        boolean hasConfigs = service.config() != null
                && service.config().configs() != null && !service.config().configs().isEmpty();
        boolean hasSecrets = service.config() != null
                && service.config().secrets() != null && !service.config().secrets().isEmpty();

        volumeManager.createConfigMap(application.namespace(), configMapName, serviceLabels,
                hasConfigs ? service.config().configs() : null);
        volumeManager.createSecret(application.namespace(), secretName, serviceLabels,
                hasSecrets ? service.config().secrets() : null);

        PodSpec podSpec = k8sDeployment.getSpec().getTemplate().getSpec();
        for (int i = 0; i < containerSpecs.size(); i++) {
            Container k8sContainer = podSpec.getContainers().get(i);
            ContainerSpec cSpec = containerSpecs.get(i);
            volumeManager.injectEnvFrom(k8sContainer, configMapName, secretName, hasConfigs, hasSecrets);
            volumeManager.applyVolumeMounts(podSpec, k8sContainer, cSpec.configMounts(), cSpec.secretMounts());
        }

        client.apps().deployments().inNamespace(application.namespace()).resource(k8sDeployment).createOrReplace();
        log.info("创建 K8s Deployment: {}/{}", application.namespace(), k8sDeployment.getMetadata().getName());
        applyNetworkResources(application.namespace(), releaseName, labels, network, allPorts);
        applyScalingResource(application.namespace(), releaseName, labels, scaling);
    }

    private void applyNetworkResources(String namespace, String releaseName,
                                       Map<String, String> labels, NetworkSpec network,
                                       List<ContainerPort> allPorts) {
        if (network != null && Boolean.TRUE.equals(network.enableService())) {
            serviceManager.createOrUpdateServices(namespace, releaseName, labels, labels, network, allPorts);
            if (Boolean.TRUE.equals(network.enableIngress())
                    && network.ingressDomain() != null && !network.ingressDomain().isEmpty()) {
                int primaryPort = allPorts.isEmpty() ? 80 : allPorts.get(0).port();
                ingressManager.createOrUpdateIngress(namespace, releaseName, labels,
                        network.ingressDomain(), releaseName, primaryPort);
            } else {
                ingressManager.deleteIngress(namespace, releaseName);
            }
        } else {
            serviceManager.deleteServices(namespace, releaseName);
            ingressManager.deleteIngress(namespace, releaseName);
        }
    }

    private void applyScalingResource(String namespace, String releaseName,
                                      Map<String, String> labels, ScalingPolicy scaling) {
        if (scaling != null && scaling.targetCpuUtilization() != null) {
            hpaManager.createOrUpdateHPA(namespace, releaseName, labels, scaling);
        } else {
            hpaManager.deleteHPA(namespace, releaseName);
        }
    }

    private void cleanupStaleWorkloads(Application application, ApplicationService service) {
        List<Deployment> existing = client.apps().deployments()
                .inNamespace(application.namespace())
                .withLabels(Map.of(LABEL_APP, application.name(), LABEL_SERVICE, service.name()))
                .list().getItems().stream()
                .filter(d -> d.getMetadata().getLabels() != null
                        && d.getMetadata().getLabels().containsKey(LABEL_WORKLOAD))
                .collect(Collectors.toList());

        Set<String> expected = service.containers().stream()
                .map(ContainerSpec::name).collect(Collectors.toSet());

        for (Deployment d : existing) {
            String wName = d.getMetadata().getLabels().get(LABEL_WORKLOAD);
            if (!expected.contains(wName)) {
                String releaseName = workloadReleaseName(application.name(), service.name(), wName);
                client.apps().deployments().inNamespace(application.namespace()).withName(releaseName).delete();
                serviceManager.deleteServices(application.namespace(), releaseName);
                ingressManager.deleteIngress(application.namespace(), releaseName);
                hpaManager.deleteHPA(application.namespace(), releaseName);
            }
        }
    }

    private static String workloadReleaseName(String appName, String serviceName, String workloadName) {
        return appName + "-" + serviceName + "-" + workloadName;
    }

    @Override
    public Optional<Application> findByNameAndNamespace(String name, String namespace) {
        Map<String, List<Deployment>> svcMap = queryHelper.listDeploymentsByService(namespace, name);
        if (svcMap.isEmpty()) return Optional.empty();

        List<ApplicationService> services = new ArrayList<>();
        svcMap.forEach((svcName, deps) -> services.add(queryHelper.buildServiceFromDeployments(svcName, deps)));
        return Optional.of(Application.restore(name, namespace, "", services));
    }

    @Override
    public List<Application> findByNamespace(String namespace) {
        Map<String, Map<String, List<Deployment>>> appMap = queryHelper.listDeploymentsByAppAndService(namespace);
        List<Application> apps = new ArrayList<>();
        appMap.forEach((appName, svcMap) -> {
            List<ApplicationService> services = new ArrayList<>();
            svcMap.forEach((svcName, deps) -> services.add(queryHelper.buildServiceFromDeployments(svcName, deps)));
            apps.add(Application.restore(appName, namespace, "", services));
        });
        return apps;
    }

    @Override
    public void delete(String name, String namespace) {
        log.warn("删除 K8s 资源: {}/{}", namespace, name);
        Map<String, String> labels = Map.of(LABEL_APP, name);
        client.apps().deployments().inNamespace(namespace).withLabels(labels).delete();
        client.configMaps().inNamespace(namespace).withLabels(labels).delete();
        client.secrets().inNamespace(namespace).withLabels(labels).delete();
        client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(namespace).withLabels(labels).delete();
        client.services().inNamespace(namespace).withLabels(labels).delete();
        client.network().v1().ingresses().inNamespace(namespace).withLabels(labels).delete();
    }

    @Override
    public void scaleWorkload(String namespace, String appName, String serviceName,
                              String workloadName, int replicas) {
        client.apps().deployments().inNamespace(namespace)
                .withName(workloadReleaseName(appName, serviceName, workloadName)).scale(replicas);
    }

    @Override
    public void updateWorkloadImage(String namespace, String appName, String serviceName,
                                    String workloadName, String image) {
        client.apps().deployments().inNamespace(namespace)
                .withName(workloadReleaseName(appName, serviceName, workloadName))
                .rolling().updateImage(Map.of(workloadName, image));
    }

    @Override
    public void restart(String namespace, String name) {
        client.apps().deployments().inNamespace(namespace).withLabel(LABEL_APP, name).list().getItems()
                .forEach(d -> client.apps().deployments().inNamespace(namespace)
                        .withName(d.getMetadata().getName()).rolling().restart());
    }

    @Override
    public void restartWorkload(String namespace, String appName, String serviceName, String workloadName) {
        client.apps().deployments().inNamespace(namespace)
                .withName(workloadReleaseName(appName, serviceName, workloadName)).rolling().restart();
    }

    @Override
    public void rollback(String namespace, String name) {
        client.apps().deployments().inNamespace(namespace).withLabel(LABEL_APP, name).list().getItems()
                .forEach(d -> client.apps().deployments().inNamespace(namespace)
                        .withName(d.getMetadata().getName()).rolling().undo());
    }

    @Override
    public void rollbackWorkload(String namespace, String appName, String serviceName, String workloadName) {
        client.apps().deployments().inNamespace(namespace)
                .withName(workloadReleaseName(appName, serviceName, workloadName)).rolling().undo();
    }

    @Override
    public String getApplicationYaml(String namespace, String name) {
        return queryHelper.exportApplicationYaml(namespace, name);
    }

    @Override
    public String getWorkloadYaml(String namespace, String name, String serviceName, String workloadName) {
        return queryHelper.exportWorkloadYaml(namespace, name, serviceName, workloadName);
    }

    @Override
    public String getApplicationLogs(String namespace, String appName, int tailLines) {
        PodList pods = client.pods().inNamespace(namespace).withLabel(LABEL_APP, appName).list();
        if (pods.getItems().isEmpty()) {
            throw new com.csm.paas.application.service.PodNotFoundException("No pods found for application");
        }
        Pod firstPod = pods.getItems().get(0);
        return client.pods().inNamespace(namespace)
                .withName(firstPod.getMetadata().getName()).tailingLines(tailLines).getLog();
    }
}
