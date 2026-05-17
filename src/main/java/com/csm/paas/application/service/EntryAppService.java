package com.csm.paas.application.service;

import com.csm.paas.domain.entry.Entry;
import com.csm.paas.domain.entry.EntryRepository;
import com.csm.paas.domain.service.ServiceDefinition;
import com.csm.paas.domain.service.ServicePort;
import com.csm.paas.domain.service.ServiceRepository;
import io.fabric8.kubernetes.api.model.IntOrString;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.networking.v1.IngressBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EntryAppService {

    private static final Logger log = LoggerFactory.getLogger(EntryAppService.class);

    private final EntryRepository entryRepository;
    private final ServiceRepository serviceRepository;
    private final KubernetesClient kubernetesClient;

    public EntryAppService(EntryRepository entryRepository, ServiceRepository serviceRepository,
                           KubernetesClient kubernetesClient) {
        this.entryRepository = entryRepository;
        this.serviceRepository = serviceRepository;
        this.kubernetesClient = kubernetesClient;
    }

    public List<Entry> listAll() {
        return entryRepository.listAll();
    }

    public List<Entry> listByNamespace(String namespace) {
        return entryRepository.findByNamespace(namespace);
    }

    public List<Entry> listByService(String serviceId) {
        return entryRepository.findByServiceId(serviceId);
    }

    public Entry get(String id) {
        return entryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Entry not found"));
    }

    @Transactional
    public Entry create(String serviceId, String namespace, String name,
                        String host, String path, int port, String protocol, boolean tls) {
        ServiceDefinition svc = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new RuntimeException("Service not found"));

        String id = UUID.randomUUID().toString();
        Entry entry = Entry.create(id, serviceId, namespace, name, host, path, port, protocol, tls);
        entryRepository.create(entry);

        syncK8sIngress(namespace, name, host, path, port, protocol, tls);
        return entry;
    }

    @Transactional
    public void delete(String id) {
        Entry entry = get(id);

        kubernetesClient.network().v1().ingresses()
                .inNamespace(entry.namespace())
                .withName(entry.name())
                .delete();

        entryRepository.delete(id);
    }

    @Transactional
    public void toggle(String id, boolean enabled) {
        Entry entry = get(id);
        Entry updated = entry.withEnabled(enabled);
        entryRepository.update(updated);

        if (enabled) {
            syncK8sIngress(entry.namespace(), entry.name(), entry.host(),
                    entry.path(), entry.port(), entry.protocol(), entry.tls());
        } else {
            kubernetesClient.network().v1().ingresses()
                    .inNamespace(entry.namespace())
                    .withName(entry.name())
                    .delete();
        }
    }

    private void syncK8sIngress(String namespace, String name, String host,
                                String path, int port, String protocol, boolean tls) {
        Ingress ingress = new IngressBuilder()
                .withNewMetadata()
                .withName(name)
                .withNamespace(namespace)
                .withAnnotations(java.util.Map.of(
                        "nginx.ingress.kubernetes.io/protocol", protocol.toLowerCase()
                ))
                .endMetadata()
                .withNewSpec()
                .addNewRule()
                .withHost(host)
                .withNewHttp()
                .addNewPath()
                .withPath(path)
                .withPathType("Prefix")
                .withNewBackend()
                .withNewService()
                .withName(name)
                .withNewPort().withNumber(port).endPort()
                .endService()
                .endBackend()
                .endPath()
                .endHttp()
                .endRule()
                .endSpec()
                .build();

        kubernetesClient.network().v1().ingresses()
                .inNamespace(namespace)
                .resource(ingress)
                .serverSideApply();

        log.info("Synced K8s Ingress {} in namespace {}", name, namespace);
    }

}
