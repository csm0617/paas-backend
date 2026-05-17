package com.csm.paas.infrastructure.k8s.service;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.Watch;
import io.fabric8.kubernetes.client.Watcher;
import org.springframework.stereotype.Service;

@Service
public class K8sWatchService {

    private final KubernetesClient kubernetesClient;

    public K8sWatchService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public Watch watchPods(String namespace, Watcher<Pod> watcher) {
        return kubernetesClient.pods().inNamespace(namespace).watch(watcher);
    }

    public Watch watchDeployments(String namespace, Watcher<Deployment> watcher) {
        return kubernetesClient.apps().deployments().inNamespace(namespace).watch(watcher);
    }
}
