package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.application.*;
import com.csm.paas.infrastructure.k8s.manager.K8sHPAManager;
import com.csm.paas.infrastructure.k8s.manager.K8sIngressManager;
import com.csm.paas.infrastructure.k8s.manager.K8sServiceManager;
import com.csm.paas.infrastructure.k8s.manager.K8sVolumeManager;
import com.csm.paas.infrastructure.k8s.mapper.DeploymentMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.fabric8.kubernetes.api.model.ServiceBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.server.mock.EnableKubernetesMockClient;
import io.fabric8.kubernetes.client.server.mock.KubernetesMockServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@EnableKubernetesMockClient(crud = true)
class K8sApplicationDeploymentRepositoryWorkloadTest {
    private KubernetesClient client;
    private KubernetesMockServer server;
    private K8sApplicationDeploymentRepository repo;

    @BeforeEach
    void setUp() {
        DeploymentMapper mapper = new DeploymentMapper(new ObjectMapper());
        K8sVolumeManager volumeManager = new K8sVolumeManager(client);
        K8sServiceManager serviceManager = new K8sServiceManager(client);
        K8sIngressManager ingressManager = new K8sIngressManager(client);
        K8sHPAManager hpaManager = new K8sHPAManager(client);
        repo = new K8sApplicationDeploymentRepository(client, mapper, volumeManager, serviceManager, ingressManager, hpaManager);
    }

    @Test
    void save_createsTwoWorkloadDeployments() {
        Application app = Application.create("myapp", "default", "", List.of(
                ApplicationService.create("users", "1.0", "", 1,
                        new ScalingPolicy(1, 1, null, null),
                        new NetworkSpec(false, "ClusterIP", false, null),
                        List.of(
                                new ContainerSpec("w1", "nginx:latest", "Always", List.of(),
                                        List.of(new ContainerPort(80, "TCP", false, null)), Map.of(),
                                        null, null, new ResourcesSpec(null, null, null, null),
                                        List.of(), List.of(),
                                        2, new ScalingPolicy(2, 3, 80, 80),
                                        new NetworkSpec(false, "ClusterIP", false, null),
                                        new SchedulingSpec(Map.of(), "", "")),
                                new ContainerSpec("w2", "nginx:latest", "Always", List.of(),
                                        List.of(new ContainerPort(80, "TCP", false, null)), Map.of(),
                                        null, null, new ResourcesSpec(null, null, null, null),
                                        List.of(), List.of(),
                                        1, new ScalingPolicy(1, 2, 80, 80),
                                        new NetworkSpec(false, "ClusterIP", false, null),
                                        new SchedulingSpec(Map.of(), "", ""))
                        ),
                        new SchedulingSpec(Map.of(), "", ""),
                        new ConfigSpec(Map.of(), Map.of(), null, null)
                )
        ));

        server.expect().patch().withPath("/api/v1/namespaces/default/services/myapp-users-w1?fieldManager=fabric8")
                .andReturn(200, new ServiceBuilder().withNewMetadata().withName("myapp-users-w1").withNamespace("default").endMetadata().build())
                .always();
        server.expect().patch().withPath("/api/v1/namespaces/default/services/myapp-users-w2?fieldManager=fabric8")
                .andReturn(200, new ServiceBuilder().withNewMetadata().withName("myapp-users-w2").withNamespace("default").endMetadata().build())
                .always();

        repo.save(app);

        var list = client.apps().deployments().inNamespace("default").list().getItems();
        assertEquals(2, list.size());

        assertTrue(list.stream().anyMatch(d -> d.getMetadata().getName().equals("myapp-users-w1") && d.getSpec().getReplicas() == 2));
        assertTrue(list.stream().anyMatch(d -> d.getMetadata().getName().equals("myapp-users-w2") && d.getSpec().getReplicas() == 1));
    }
}
