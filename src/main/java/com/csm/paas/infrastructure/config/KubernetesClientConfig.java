package com.csm.paas.infrastructure.config;

import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.ConfigBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import java.io.IOException;
import java.io.InputStream;

@Configuration
public class KubernetesClientConfig {

    private static final Logger logger = LoggerFactory.getLogger(KubernetesClientConfig.class);

    private final com.csm.paas.infrastructure.config.KubernetesProperties kubernetesProperties;
    private final ResourceLoader resourceLoader;

    public KubernetesClientConfig(KubernetesProperties kubernetesProperties, ResourceLoader resourceLoader) {
        this.kubernetesProperties = kubernetesProperties;
        this.resourceLoader = resourceLoader;
    }

    @Bean(destroyMethod = "close")
    public KubernetesClient kubernetesClient() throws IOException {
        Config config = null;

        if (kubernetesProperties.getKubeconfig() != null && !kubernetesProperties.getKubeconfig().trim().isEmpty()) {
            Resource resource = resourceLoader.getResource(kubernetesProperties.getKubeconfig());
            if (resource.exists() && resource.isReadable()) {
                logger.info("Initializing Kubernetes client from kubeconfig resource: {}", kubernetesProperties.getKubeconfig());
                try (InputStream is = resource.getInputStream()) {
                    String kubeconfigContents = new String(is.readAllBytes());
                    config = Config.fromKubeconfig(kubeconfigContents);
                    config = new ConfigBuilder(config).withTrustCerts(kubernetesProperties.isTrustCerts()).build();
                    if (kubernetesProperties.isTrustCerts()) {
                        logger.warn("Kubernetes client is configured to trust all certificates");
                    }
                }
            } else {
                logger.error("Kubeconfig resource not found or not readable at: {}", kubernetesProperties.getKubeconfig());
            }
        }

        if (config == null) {
            if (kubernetesProperties.getMasterUrl() != null && !kubernetesProperties.getMasterUrl().trim().isEmpty()) {
                logger.info("Initializing Kubernetes client using master URL: {}", kubernetesProperties.getMasterUrl());
                config = new ConfigBuilder()
                        .withMasterUrl(kubernetesProperties.getMasterUrl())
                        .withOauthToken(kubernetesProperties.getOauthToken())
                        .withTrustCerts(kubernetesProperties.isTrustCerts())
                        .build();
            } else {
                logger.info("Initializing Kubernetes client using auto-configuration");
                config = Config.autoConfigure(null);
            }
        }

        return new KubernetesClientBuilder().withConfig(config).build();
    }
}
