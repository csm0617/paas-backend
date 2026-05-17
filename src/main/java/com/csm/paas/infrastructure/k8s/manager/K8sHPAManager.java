package com.csm.paas.infrastructure.k8s.manager;

import com.csm.paas.domain.application.ScalingPolicy;
import io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscaler;
import io.fabric8.kubernetes.api.model.autoscaling.v2.HorizontalPodAutoscalerBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class K8sHPAManager {

    private static final Logger log = LoggerFactory.getLogger(K8sHPAManager.class);

    private final KubernetesClient client;

    public K8sHPAManager(KubernetesClient client) {
        this.client = client;
    }

    public void createOrUpdateHPA(String namespace, String releaseName,
                                  Map<String, String> labels, ScalingPolicy scaling) {
        if (scaling == null || scaling.targetCpuUtilization() == null) {
            deleteHPA(namespace, releaseName);
            return;
        }

        HorizontalPodAutoscaler hpa = new HorizontalPodAutoscalerBuilder()
                .withNewMetadata()
                .withName(releaseName + "-hpa")
                .withNamespace(namespace)
                .withLabels(labels)
                .endMetadata()
                .withNewSpec()
                .withNewScaleTargetRef()
                .withApiVersion("apps/v1")
                .withKind("Deployment")
                .withName(releaseName)
                .endScaleTargetRef()
                .withMinReplicas(scaling.minReplicas())
                .withMaxReplicas(scaling.maxReplicas())
                .addNewMetric()
                .withType("Resource")
                .withNewResource()
                .withName("cpu")
                .withNewTarget()
                .withType("Utilization")
                .withAverageUtilization(scaling.targetCpuUtilization())
                .endTarget()
                .endResource()
                .endMetric()
                .endSpec()
                .build();

        client.autoscaling().v2().horizontalPodAutoscalers()
                .inNamespace(namespace).resource(hpa).createOrReplace();
        log.info("创建/更新 K8s HPA: {}/{}", namespace, releaseName);
    }

    public void deleteHPA(String namespace, String releaseName) {
        log.warn("删除 K8s HPA: {}/{}", namespace, releaseName);
        client.autoscaling().v2().horizontalPodAutoscalers()
                .inNamespace(namespace).withName(releaseName + "-hpa").delete();
    }
}
