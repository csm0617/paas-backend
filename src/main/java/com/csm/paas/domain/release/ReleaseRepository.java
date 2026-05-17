package com.csm.paas.domain.release;

import java.util.List;
import java.util.Optional;

public interface ReleaseRepository {
    Release create(Release release, List<ReleaseVersion> versions);
    void updateStatus(String releaseId, ReleaseStatus status, String deploymentId, String statusReason, String statusMessage);
    long nextSeq(String serviceId);
    Optional<Release> findById(String releaseId);
    List<Release> listByServiceId(String serviceId);
    Optional<Release> findLatestSucceeded(String serviceId);
    List<ReleaseVersion> findVersionsByReleaseId(String releaseId);
}
