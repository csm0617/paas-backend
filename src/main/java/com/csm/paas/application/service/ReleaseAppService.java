package com.csm.paas.application.service;

import com.csm.paas.domain.release.Release;
import com.csm.paas.domain.release.ReleaseRepository;
import com.csm.paas.domain.release.ReleaseVersion;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReleaseAppService {

    private final ServiceAppService serviceAppService;
    private final ReleaseRepository releaseRepository;

    public ReleaseAppService(ServiceAppService serviceAppService, ReleaseRepository releaseRepository) {
        this.serviceAppService = serviceAppService;
        this.releaseRepository = releaseRepository;
    }

    public Release createAndDeploy(String namespace, String serviceName, String strategy, List<ReleaseVersion> versions) {
        return serviceAppService.deployRelease(namespace, serviceName, strategy, versions);
    }

    public Release rollback(String namespace, String serviceName) {
        return serviceAppService.rollback(namespace, serviceName);
    }

    public Release getRelease(String releaseId) {
        return releaseRepository.findById(releaseId)
                .orElseThrow(() -> new RuntimeException("Release not found"));
    }

    public List<Release> listByService(String namespace, String serviceName) {
        var svc = serviceAppService.get(namespace, serviceName);
        return releaseRepository.listByServiceId(svc.id());
    }

    public List<ReleaseVersion> getVersions(String releaseId) {
        return releaseRepository.findVersionsByReleaseId(releaseId);
    }
}
