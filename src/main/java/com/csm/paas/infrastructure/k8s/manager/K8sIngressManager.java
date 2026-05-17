package com.csm.paas.infrastructure.k8s.manager;

import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.networking.v1.IngressBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class K8sIngressManager {

    private static final Logger log = LoggerFactory.getLogger(K8sIngressManager.class);

    private final KubernetesClient client;

    public K8sIngressManager(KubernetesClient client) {
        this.client = client;
    }

    public void createOrUpdateIngress(String namespace, String releaseName,
                                      Map<String, String> labels, String domain,
                                      String targetServiceName, int targetPort) {
        Ingress ingress = new IngressBuilder()
                .withNewMetadata()
                .withName(releaseName)
                .withNamespace(namespace)
                .withLabels(labels)
                .endMetadata()
                .withNewSpec()
                .addNewRule()
                .withHost(domain)
                .withNewHttp()
                .addNewPath()
                .withPath("/")
                .withPathType("Prefix")
                .withNewBackend()
                .withNewService()
                .withName(targetServiceName)
                .withNewPort().withNumber(targetPort).endPort()
                .endService()
                .endBackend()
                .endPath()
                .endHttp()
                .endRule()
                .endSpec()
                .build();

        client.network().v1().ingresses().inNamespace(namespace).resource(ingress).serverSideApply();
        log.info("创建/更新 K8s Ingress: {}/{}", namespace, releaseName);
    }

    public void deleteIngress(String namespace, String releaseName) {
        log.warn("删除 K8s Ingress: {}/{}", namespace, releaseName);
        client.network().v1().ingresses().inNamespace(namespace).withName(releaseName).delete();
    }
}
