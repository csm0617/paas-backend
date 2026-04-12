package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.namespace.Namespace;
import io.fabric8.kubernetes.api.model.NamespaceBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.server.mock.EnableKubernetesMockClient;
import io.fabric8.kubernetes.client.server.mock.KubernetesMockServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@EnableKubernetesMockClient
class K8sNamespaceRepositoryTest {

    private KubernetesClient client;
    private KubernetesMockServer server;

    private K8sNamespaceRepository repository;

    @BeforeEach
    void setUp() {
        repository = new K8sNamespaceRepository(client);
    }

    @Test
    void testSave() {
        Namespace domainNs = new Namespace();
        domainNs.setName("test-ns");
        domainNs.setLabels(Map.of("env", "test"));

        // Mock ServerSideApply response
        io.fabric8.kubernetes.api.model.Namespace appliedNs = new NamespaceBuilder()
                .withNewMetadata()
                .withName("test-ns")
                .withLabels(Map.of("env", "test"))
                .endMetadata()
                .withNewStatus()
                .withPhase("Active")
                .endStatus()
                .build();
        
        server.expect().patch().withPath("/api/v1/namespaces/test-ns?fieldManager=fabric8")
                .andReturn(200, appliedNs)
                .always();

        Namespace result = repository.save(domainNs);

        assertNotNull(result);
        assertEquals("test-ns", result.getName());
        assertEquals("test", result.getLabels().get("env"));
        assertEquals("Active", result.getStatus());
    }

    @Test
    void testFindByName_Exists() {
        io.fabric8.kubernetes.api.model.Namespace mockNs = new NamespaceBuilder()
                .withNewMetadata()
                .withName("existing-ns")
                .endMetadata()
                .build();

        server.expect().get().withPath("/api/v1/namespaces/existing-ns")
                .andReturn(200, mockNs)
                .once();

        Optional<Namespace> result = repository.findByName("existing-ns");

        assertTrue(result.isPresent());
        assertEquals("existing-ns", result.get().getName());
    }

    @Test
    void testFindByName_NotFound() {
        server.expect().get().withPath("/api/v1/namespaces/non-existent-ns")
                .andReturn(404, "Not Found")
                .once();

        Optional<Namespace> result = repository.findByName("non-existent-ns");

        assertFalse(result.isPresent());
    }

    @Test
    void testFindAll() {
        io.fabric8.kubernetes.api.model.Namespace mockNs1 = new NamespaceBuilder()
                .withNewMetadata().withName("ns1").endMetadata().build();
        io.fabric8.kubernetes.api.model.Namespace mockNs2 = new NamespaceBuilder()
                .withNewMetadata().withName("ns2").endMetadata().build();

        io.fabric8.kubernetes.api.model.NamespaceList nsList = new io.fabric8.kubernetes.api.model.NamespaceList();
        nsList.setItems(List.of(mockNs1, mockNs2));

        server.expect().get().withPath("/api/v1/namespaces")
                .andReturn(200, nsList)
                .once();

        List<Namespace> result = repository.findAll();

        assertEquals(2, result.size());
        assertEquals("ns1", result.get(0).getName());
        assertEquals("ns2", result.get(1).getName());
    }

    @Test
    void testDelete() {
        server.expect().delete().withPath("/api/v1/namespaces/ns-to-delete")
                .andReturn(200, "Deleted")
                .once();

        assertDoesNotThrow(() -> repository.delete("ns-to-delete"));
    }
}
