package com.csm.paas.infrastructure.mysql;

import com.csm.paas.domain.release.Release;
import com.csm.paas.domain.release.ReleaseRepository;
import com.csm.paas.domain.release.ReleaseStatus;
import com.csm.paas.domain.release.ReleaseVersion;
import com.csm.paas.domain.service.ServiceDefinition;
import com.csm.paas.domain.service.ServicePort;
import com.csm.paas.domain.service.ServiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class MySqlServiceReleaseRepositoryTest {

    @Autowired
    ServiceRepository serviceRepository;

    @Autowired
    ReleaseRepository releaseRepository;

    String namespace;
    String serviceName;

    @BeforeEach
    void setUp() {
        namespace = "test-" + UUID.randomUUID().toString().substring(0, 8);
        serviceName = "svc-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    @Transactional
    void createServiceAndRelease_seqIncrements() {
        ServiceDefinition svc = serviceRepository.create(ServiceDefinition.create(
                null,
                namespace,
                serviceName,
                "demo",
                null,
                List.of(new ServicePort(80, "TCP"), new ServicePort(53, "UDP"))
        ));
        assertNotNull(svc.id());

        long seq1 = releaseRepository.nextSeq(svc.id());
        long seq2 = releaseRepository.nextSeq(svc.id());
        assertEquals(seq1 + 1, seq2);

        String releaseId = UUID.randomUUID().toString();
        Release r = new Release(
                releaseId,
                svc.id(),
                seq1,
                "rolling",
                ReleaseStatus.SUBMITTED,
                null,
                null,
                null,
                null,
                null,
                null
        );
        releaseRepository.create(r, List.of(new ReleaseVersion(
                UUID.randomUUID().toString(),
                releaseId,
                "v1",
                "nginx:latest",
                1,
                null,
                null,
                null,
                null
        )));

        releaseRepository.updateStatus(releaseId, ReleaseStatus.DEPLOYING, null, null, null);
        Release loaded = releaseRepository.findById(releaseId).orElseThrow();
        assertEquals(ReleaseStatus.DEPLOYING, loaded.status());
    }
}

