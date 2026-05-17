package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.application.Application;
import com.csm.paas.domain.application.ApplicationService;
import com.csm.paas.domain.application.ContainerSpec;
import com.csm.paas.domain.application.DeploymentStatus;
import com.csm.paas.domain.application.NetworkSpec;
import com.csm.paas.domain.application.SchedulingSpec;
import com.csm.paas.domain.application.ScalingPolicy;
import com.csm.paas.infrastructure.k8s.mapper.DeploymentMapper;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentList;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.utils.Serialization;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class K8sResourceQueryHelper {

    private static final Logger log = LoggerFactory.getLogger(K8sResourceQueryHelper.class);

    private static final String LABEL_APP = "paas.csm.com/app";
    private static final String LABEL_SERVICE = "paas.csm.com/service";
    private static final String LABEL_WORKLOAD = "paas.csm.com/workload";

    private final KubernetesClient client;
    private final DeploymentMapper mapper;

    public K8sResourceQueryHelper(KubernetesClient client, DeploymentMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    public DeploymentMapper getMapper() {
        return mapper;
    }

    public Map<String, List<Deployment>> listDeploymentsByService(String namespace, String appName) {
        DeploymentList deployments = client.apps().deployments()
                .inNamespace(namespace).withLabel(LABEL_APP, appName).list();
        Map<String, List<Deployment>> result = new HashMap<>();
        for (Deployment d : deployments.getItems()) {
            var labels = d.getMetadata().getLabels();
            if (labels == null) continue;
            String svc = labels.get(LABEL_SERVICE);
            if (svc == null) continue;
            result.computeIfAbsent(svc, k -> new ArrayList<>()).add(d);
        }
        return result;
    }

    public Map<String, Map<String, List<Deployment>>> listDeploymentsByAppAndService(String namespace) {
        DeploymentList deployments = client.apps().deployments()
                .inNamespace(namespace).withLabel("managed-by", "paas-platform").list();
        Map<String, Map<String, List<Deployment>>> result = new HashMap<>();
        for (Deployment d : deployments.getItems()) {
            var labels = d.getMetadata().getLabels();
            if (labels == null) continue;
            String app = labels.get(LABEL_APP);
            String svc = labels.get(LABEL_SERVICE);
            if (app == null || svc == null) continue;
            result.computeIfAbsent(app, k -> new HashMap<>())
                    .computeIfAbsent(svc, k -> new ArrayList<>()).add(d);
        }
        return result;
    }

    public ApplicationService buildServiceFromDeployments(String svcName, List<Deployment> svcDeployments) {
        boolean isWorkloadMode = svcDeployments.stream()
                .anyMatch(d -> d.getMetadata().getLabels().containsKey(LABEL_WORKLOAD));
        if (isWorkloadMode) {
            List<ContainerSpec> containers = svcDeployments.stream()
                    .filter(d -> d.getMetadata().getLabels().containsKey(LABEL_WORKLOAD))
                    .map(mapper::toWorkloadContainerSpec)
                    .collect(Collectors.toList());
            return ApplicationService.restore(svcName, "1.0", "", 1,
                    new ScalingPolicy(1, 1, null, null),
                    new NetworkSpec(false, "ClusterIP", false, null),
                    containers, new SchedulingSpec(Map.of(), "", ""),
                    null, DeploymentStatus.RUNNING);
        }
        if (!svcDeployments.isEmpty()) {
            return mapper.toApplicationService(svcDeployments.get(0));
        }
        return null;
    }

    public String exportApplicationYaml(String namespace, String name) {
        Map<String, String> labels = Map.of(LABEL_APP, name);
        StringBuilder sb = new StringBuilder();
        client.apps().deployments().inNamespace(namespace).withLabels(labels).list()
                .getItems().forEach(d -> sb.append(Serialization.asYaml(d)).append("---\n"));
        client.configMaps().inNamespace(namespace).withLabels(labels).list()
                .getItems().forEach(cm -> sb.append(Serialization.asYaml(cm)).append("---\n"));
        client.secrets().inNamespace(namespace).withLabels(labels).list()
                .getItems().forEach(s -> sb.append(Serialization.asYaml(s)).append("---\n"));
        client.services().inNamespace(namespace).withLabels(labels).list()
                .getItems().forEach(s -> sb.append(Serialization.asYaml(s)).append("---\n"));
        client.network().v1().ingresses().inNamespace(namespace).withLabels(labels).list()
                .getItems().forEach(i -> sb.append(Serialization.asYaml(i)).append("---\n"));
        if (sb.length() == 0) {
            throw new com.csm.paas.application.service.ApplicationNotFoundException(name, namespace);
        }
        return sb.toString();
    }

    public String exportWorkloadYaml(String namespace, String appName, String serviceName, String workloadName) {
        Map<String, String> labels = Map.of(LABEL_APP, appName, LABEL_SERVICE, serviceName, LABEL_WORKLOAD, workloadName);
        StringBuilder sb = new StringBuilder();
        client.apps().deployments().inNamespace(namespace).withLabels(labels).list().getItems()
                .forEach(d -> sb.append(Serialization.asYaml(d)).append("---\n"));
        client.services().inNamespace(namespace).withLabels(labels).list().getItems()
                .forEach(s -> sb.append(Serialization.asYaml(s)).append("---\n"));
        client.network().v1().ingresses().inNamespace(namespace).withLabels(labels).list().getItems()
                .forEach(i -> sb.append(Serialization.asYaml(i)).append("---\n"));
        client.autoscaling().v2().horizontalPodAutoscalers().inNamespace(namespace).withLabels(labels).list().getItems()
                .forEach(h -> sb.append(Serialization.asYaml(h)).append("---\n"));
        if (sb.length() == 0) {
            throw new com.csm.paas.application.service.ApplicationNotFoundException(appName, namespace);
        }
        return sb.toString();
    }
}
