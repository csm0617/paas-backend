package com.csm.paas.infrastructure.k8s.operations;

import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentList;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

@Service
public class DeploymentOperations {

    private final KubernetesClient client;

    public DeploymentOperations(KubernetesClient client) {
        this.client = client;
    }

    public Deployment createOrUpdate(String namespace, Deployment deployment) {
        return client.apps().deployments().inNamespace(namespace).resource(deployment).createOrReplace();
    }

    public Deployment get(String namespace, String name) {
        return client.apps().deployments().inNamespace(namespace).withName(name).get();
    }

    public DeploymentList list(String namespace) {
        return client.apps().deployments().inNamespace(namespace).list();
    }

    public Boolean delete(String namespace, String name) {
        return client.apps().deployments().inNamespace(namespace).withName(name).delete().size() > 0;
    }

    public Deployment scale(String namespace, String name, int replicas) {
        return client.apps().deployments().inNamespace(namespace).withName(name).scale(replicas);
    }
    
    public String getPodLogs(String namespace, String podName, String containerName) {
        if (containerName != null && !containerName.isEmpty()) {
            return client.pods().inNamespace(namespace).withName(podName).inContainer(containerName).getLog();
        }
        return client.pods().inNamespace(namespace).withName(podName).getLog();
    }
}
