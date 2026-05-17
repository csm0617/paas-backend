package com.csm.paas.infrastructure.k8s.manager;

import com.csm.paas.domain.application.ConfigMount;
import com.csm.paas.domain.application.SecretMount;
import io.fabric8.kubernetes.api.model.ConfigMap;
import io.fabric8.kubernetes.api.model.ConfigMapBuilder;
import io.fabric8.kubernetes.api.model.ConfigMapVolumeSourceBuilder;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.EnvFromSourceBuilder;
import io.fabric8.kubernetes.api.model.KeyToPathBuilder;
import io.fabric8.kubernetes.api.model.PodSpec;
import io.fabric8.kubernetes.api.model.Secret;
import io.fabric8.kubernetes.api.model.SecretBuilder;
import io.fabric8.kubernetes.api.model.SecretVolumeSourceBuilder;
import io.fabric8.kubernetes.api.model.VolumeBuilder;
import io.fabric8.kubernetes.api.model.VolumeMountBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class K8sVolumeManager {

    private static final Logger log = LoggerFactory.getLogger(K8sVolumeManager.class);

    private final KubernetesClient client;

    public K8sVolumeManager(KubernetesClient client) {
        this.client = client;
    }

    public void createConfigMap(String namespace, String name, Map<String, String> labels, Map<String, String> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        ConfigMap configMap = new ConfigMapBuilder()
                .withNewMetadata()
                .withName(name)
                .withNamespace(namespace)
                .withLabels(labels)
                .endMetadata()
                .withData(data)
                .build();
        client.configMaps().inNamespace(namespace).resource(configMap).createOrReplace();
        log.info("创建 K8s ConfigMap: {}/{}", namespace, name);
    }

    public void createSecret(String namespace, String name, Map<String, String> labels, Map<String, String> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        Map<String, String> encoded = new HashMap<>();
        data.forEach((k, v) -> encoded.put(k, Base64.getEncoder().encodeToString(v.getBytes())));
        Secret secret = new SecretBuilder()
                .withNewMetadata()
                .withName(name)
                .withNamespace(namespace)
                .withLabels(labels)
                .endMetadata()
                .withData(encoded)
                .build();
        client.secrets().inNamespace(namespace).resource(secret).createOrReplace();
        log.info("创建 K8s Secret: {}/{}", namespace, name);
    }

    public void injectEnvFrom(Container k8sContainer, String configMapName, String secretName,
                              boolean hasConfigs, boolean hasSecrets) {
        if (hasConfigs) {
            if (k8sContainer.getEnvFrom() == null) {
                k8sContainer.setEnvFrom(new ArrayList<>());
            }
            k8sContainer.getEnvFrom().add(new EnvFromSourceBuilder()
                    .withNewConfigMapRef()
                    .withName(configMapName)
                    .endConfigMapRef()
                    .build());
        }
        if (hasSecrets) {
            if (k8sContainer.getEnvFrom() == null) {
                k8sContainer.setEnvFrom(new ArrayList<>());
            }
            k8sContainer.getEnvFrom().add(new EnvFromSourceBuilder()
                    .withNewSecretRef()
                    .withName(secretName)
                    .endSecretRef()
                    .build());
        }
    }

    public void applyVolumeMounts(PodSpec podSpec, Container k8sContainer,
                                  List<ConfigMount> configMounts, List<SecretMount> secretMounts) {
        if (podSpec.getVolumes() == null) {
            podSpec.setVolumes(new ArrayList<>());
        }
        if (k8sContainer.getVolumeMounts() == null) {
            k8sContainer.setVolumeMounts(new ArrayList<>());
        }

        int configVolIndex = 0;
        int secretVolIndex = 0;

        if (configMounts != null) {
            for (ConfigMount cm : configMounts) {
                if (cm.configMapName() == null || cm.configMapName().isBlank()
                        || cm.mountPath() == null || cm.mountPath().isBlank()) {
                    continue;
                }
                String volName = "config-vol-" + configVolIndex++;
                appendConfigMapVolume(podSpec, volName, cm);
                appendVolumeMount(k8sContainer, volName, cm.mountPath(), cm.subPath(), cm.key());
            }
        }

        if (secretMounts != null) {
            for (SecretMount sm : secretMounts) {
                if (sm.secretName() == null || sm.secretName().isBlank()
                        || sm.mountPath() == null || sm.mountPath().isBlank()) {
                    continue;
                }
                String volName = "secret-vol-" + secretVolIndex++;
                appendSecretVolume(podSpec, volName, sm);
                appendVolumeMount(k8sContainer, volName, sm.mountPath(), sm.subPath(), sm.key());
            }
        }
    }

    private void appendConfigMapVolume(PodSpec podSpec, String volName, ConfigMount cm) {
        ConfigMapVolumeSourceBuilder builder = new ConfigMapVolumeSourceBuilder()
                .withName(cm.configMapName());
        if (cm.defaultMode() != null) {
            builder.withDefaultMode(cm.defaultMode());
        }
        if (cm.subPath() && cm.key() != null && !cm.key().isBlank()) {
            builder.withItems(new KeyToPathBuilder().withKey(cm.key()).withPath(cm.key()).build());
        }
        podSpec.getVolumes().add(new VolumeBuilder()
                .withName(volName)
                .withConfigMap(builder.build())
                .build());
    }

    private void appendSecretVolume(PodSpec podSpec, String volName, SecretMount sm) {
        SecretVolumeSourceBuilder builder = new SecretVolumeSourceBuilder()
                .withSecretName(sm.secretName());
        if (sm.defaultMode() != null) {
            builder.withDefaultMode(sm.defaultMode());
        }
        if (sm.subPath() && sm.key() != null && !sm.key().isBlank()) {
            builder.withItems(new KeyToPathBuilder().withKey(sm.key()).withPath(sm.key()).build());
        }
        podSpec.getVolumes().add(new VolumeBuilder()
                .withName(volName)
                .withSecret(builder.build())
                .build());
    }

    private void appendVolumeMount(Container k8sContainer, String volName,
                                   String mountPath, boolean subPath, String key) {
        VolumeMountBuilder vmBuilder = new VolumeMountBuilder().withName(volName);
        if (subPath && key != null && !key.isBlank()) {
            String finalMountPath = mountPath;
            if (finalMountPath.endsWith("/")) {
                finalMountPath += key;
            } else if (!finalMountPath.endsWith("/" + key)) {
                finalMountPath += "/" + key;
            }
            vmBuilder.withMountPath(finalMountPath).withSubPath(key);
        } else {
            vmBuilder.withMountPath(mountPath);
        }
        k8sContainer.getVolumeMounts().add(vmBuilder.build());
    }
}
