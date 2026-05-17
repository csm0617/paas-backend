package com.csm.paas.infrastructure.k8s.service;

import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.dsl.ExecListener;
import io.fabric8.kubernetes.client.dsl.ExecWatch;
import io.fabric8.kubernetes.client.dsl.LogWatch;
import org.springframework.stereotype.Service;

import java.io.OutputStream;

@Service
public class K8sExecService {

    private final KubernetesClient kubernetesClient;

    public K8sExecService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public ExecWatch execTerminal(String namespace, String podName, ExecListener listener) {
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .withName(podName)
                .redirectingInput()
                .redirectingOutput()
                .redirectingError()
                .withTTY()
                .usingListener(listener)
                .exec("sh", "-c", "bash || sh");
    }

    public LogWatch watchLogs(String namespace, String podName, int tailingLines, OutputStream out) {
        return kubernetesClient.pods()
                .inNamespace(namespace)
                .withName(podName)
                .tailingLines(tailingLines)
                .watchLog(out);
    }
}
