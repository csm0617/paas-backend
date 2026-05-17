package com.csm.paas.application.service;

import com.csm.paas.domain.release.Release;
import com.csm.paas.domain.release.ReleaseRepository;
import com.csm.paas.domain.release.ReleaseStatus;
import com.csm.paas.domain.release.ReleaseVersion;
import com.csm.paas.domain.service.*;
import io.fabric8.kubernetes.api.model.Pod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ServiceAppService {

    private static final Logger log = LoggerFactory.getLogger(ServiceAppService.class);

    private final ServiceRepository serviceRepository;
    private final ServiceRuntimeRepository serviceRuntimeRepository;
    private final ReleaseRepository releaseRepository;

    public ServiceAppService(ServiceRepository serviceRepository,
                             ServiceRuntimeRepository serviceRuntimeRepository,
                             ReleaseRepository releaseRepository) {
        this.serviceRepository = serviceRepository;
        this.serviceRuntimeRepository = serviceRuntimeRepository;
        this.releaseRepository = releaseRepository;
    }

    public ServiceDefinition create(String namespace, String name, String description,
                                    String protocol, List<ServicePort> ports) {
        String id = UUID.randomUUID().toString();
        ServiceDefinition service = ServiceDefinition.create(id, namespace, name, description,
                protocol != null ? protocol : "TCP", ports);
        return serviceRepository.create(service);
    }

    public ServiceDefinition get(String namespace, String name) {
        ServiceDefinition svc = serviceRepository.findByNamespaceAndName(namespace, name)
                .orElseThrow(() -> new RuntimeException("Service not found"));
        return enrichRuntime(svc);
    }

    public List<ServiceDefinition> listByNamespace(String namespace) {
        return serviceRepository.listByNamespace(namespace).stream()
                .map(this::enrichRuntime)
                .toList();
    }

    public List<ServiceDefinition> listAll() {
        return serviceRepository.listAll().stream()
                .map(this::enrichRuntime)
                .toList();
    }

    public void delete(String namespace, String name) {
        serviceRuntimeRepository.delete(namespace, name);
        serviceRepository.delete(namespace, name);
    }

    @Transactional
    public Release deployRelease(String namespace, String serviceName, String strategy,
                                 List<ReleaseVersion> versions) {
        if (versions == null || versions.isEmpty()) {
            throw new IllegalArgumentException("versions is required");
        }

        ServiceDefinition svc = serviceRepository.findByNamespaceAndName(namespace, serviceName)
                .orElseThrow(() -> new RuntimeException("Service not found"));

        ReleaseVersion primaryVersion = versions.get(0);
        ReleaseVersion version = new ReleaseVersion(
                UUID.randomUUID().toString(), null,
                primaryVersion.versionName(), primaryVersion.image(),
                primaryVersion.replicas(),
                primaryVersion.requestsCpu(), primaryVersion.requestsMemory(),
                primaryVersion.limitsCpu(), primaryVersion.limitsMemory()
        );

        String releaseId = UUID.randomUUID().toString();
        long seq = releaseRepository.nextSeq(svc.id());

        Release release = new Release(releaseId, svc.id(), seq,
                strategy != null ? strategy : "RollingUpdate",
                ReleaseStatus.SUBMITTED, null, null, null, null, null, null);

        releaseRepository.create(release, List.of(version));

        releaseRepository.updateStatus(releaseId, ReleaseStatus.DEPLOYING, null, null, null);
        try {
            serviceRuntimeRepository.deploy(
                    namespace, serviceName, primaryVersion.image(),
                    primaryVersion.replicas(),
                    primaryVersion.requestsCpu(), primaryVersion.requestsMemory(),
                    primaryVersion.limitsCpu(), primaryVersion.limitsMemory(),
                    svc.ports(), Map.of()
            );

            serviceRepository.updateCurrentRelease(svc.id(),
                    primaryVersion.versionName(), primaryVersion.image(),
                    primaryVersion.replicas());

            releaseRepository.updateStatus(releaseId, ReleaseStatus.SUCCEEDED,
                    null, null, null);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "Deploy failed";
            releaseRepository.updateStatus(releaseId, ReleaseStatus.FAILED,
                    null, "APPLY_FAILED", msg);
        }

        return releaseRepository.findById(releaseId)
                .orElseThrow(() -> new RuntimeException("Release not found"));
    }

    @Transactional
    public Release rollback(String namespace, String serviceName) {
        ServiceDefinition svc = serviceRepository.findByNamespaceAndName(namespace, serviceName)
                .orElseThrow(() -> new RuntimeException("Service not found"));

        Release latestSucceeded = releaseRepository.findLatestSucceeded(svc.id())
                .orElseThrow(() -> new RuntimeException("No succeeded release to rollback to"));

        List<ReleaseVersion> lastVersions = releaseRepository.findVersionsByReleaseId(latestSucceeded.id());
        if (lastVersions.isEmpty()) {
            throw new RuntimeException("No versions found in latest release");
        }

        ReleaseVersion target = lastVersions.get(0);
        String newReleaseId = UUID.randomUUID().toString();
        long seq = releaseRepository.nextSeq(svc.id());

        ReleaseVersion rollbackVersion = new ReleaseVersion(
                UUID.randomUUID().toString(), newReleaseId,
                target.versionName(), target.image(),
                target.replicas(), target.requestsCpu(), target.requestsMemory(),
                target.limitsCpu(), target.limitsMemory()
        );

        Release rollbackRelease = new Release(newReleaseId, svc.id(), seq,
                latestSucceeded.strategy(), ReleaseStatus.SUBMITTED,
                null, null, null, null, null, latestSucceeded.id());

        releaseRepository.create(rollbackRelease, List.of(rollbackVersion));

        releaseRepository.updateStatus(newReleaseId, ReleaseStatus.DEPLOYING, null, null, null);
        try {
            serviceRuntimeRepository.deploy(
                    namespace, serviceName, target.image(),
                    target.replicas(),
                    target.requestsCpu(), target.requestsMemory(),
                    target.limitsCpu(), target.limitsMemory(),
                    svc.ports(), Map.of()
            );

            serviceRepository.updateCurrentRelease(svc.id(),
                    target.versionName(), target.image(), target.replicas());

            releaseRepository.updateStatus(newReleaseId, ReleaseStatus.SUCCEEDED,
                    null, null, null);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "Rollback failed";
            releaseRepository.updateStatus(newReleaseId, ReleaseStatus.FAILED,
                    null, "ROLLBACK_FAILED", msg);
        }

        return releaseRepository.findById(newReleaseId)
                .orElseThrow(() -> new RuntimeException("Release not found"));
    }

    public void scale(String namespace, String serviceName, int replicas) {
        serviceRuntimeRepository.scale(namespace, serviceName, replicas);
        ServiceDefinition svc = serviceRepository.findByNamespaceAndName(namespace, serviceName)
                .orElseThrow(() -> new RuntimeException("Service not found"));
        serviceRepository.updateCurrentRelease(svc.id(), svc.currentVersion(), svc.currentImage(), replicas);
    }

    public void stop(String namespace, String serviceName) {
        serviceRuntimeRepository.scale(namespace, serviceName, 0);
    }

    public void start(String namespace, String serviceName) {
        ServiceDefinition svc = get(namespace, serviceName);
        int targetReplicas = svc.desiredReplicas() > 0 ? svc.desiredReplicas() : 1;
        serviceRuntimeRepository.scale(namespace, serviceName, targetReplicas);
    }

    public void restart(String namespace, String serviceName) {
        serviceRuntimeRepository.restart(namespace, serviceName);
    }

    public List<Pod> getPods(String namespace, String serviceName) {
        return serviceRuntimeRepository.getPods(namespace, serviceName);
    }

    private ServiceDefinition enrichRuntime(ServiceDefinition svc) {
        try {
            ServiceStatus status = serviceRuntimeRepository.computeStatus(svc.namespace(), svc.name());
            int readyReplicas = serviceRuntimeRepository.getReadyReplicas(svc.namespace(), svc.name());
            return svc.withRuntime(status, readyReplicas);
        } catch (Exception e) {
            log.warn("Failed to get runtime status for service {}/{}: {}",
                    svc.namespace(), svc.name(), e.getMessage());
            return svc.withRuntime(ServiceStatus.UNKNOWN, 0);
        }
    }
}
