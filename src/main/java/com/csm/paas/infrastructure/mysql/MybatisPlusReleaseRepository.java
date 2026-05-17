package com.csm.paas.infrastructure.mysql;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csm.paas.domain.release.Release;
import com.csm.paas.domain.release.ReleaseRepository;
import com.csm.paas.domain.release.ReleaseStatus;
import com.csm.paas.domain.release.ReleaseVersion;
import com.csm.paas.infrastructure.mysql.entity.ReleaseEntity;
import com.csm.paas.infrastructure.mysql.entity.ReleaseVersionEntity;
import com.csm.paas.infrastructure.mysql.entity.ServiceReleaseSeqEntity;
import com.csm.paas.infrastructure.mysql.mapper.ReleaseMapper;
import com.csm.paas.infrastructure.mysql.mapper.ReleaseVersionMapper;
import com.csm.paas.infrastructure.mysql.mapper.ServiceReleaseSeqMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MybatisPlusReleaseRepository implements ReleaseRepository {

    private final ReleaseMapper releaseMapper;
    private final ReleaseVersionMapper releaseVersionMapper;
    private final ServiceReleaseSeqMapper serviceReleaseSeqMapper;

    public MybatisPlusReleaseRepository(ReleaseMapper releaseMapper, ReleaseVersionMapper releaseVersionMapper, ServiceReleaseSeqMapper serviceReleaseSeqMapper) {
        this.releaseMapper = releaseMapper;
        this.releaseVersionMapper = releaseVersionMapper;
        this.serviceReleaseSeqMapper = serviceReleaseSeqMapper;
    }

    @Override
    @Transactional
    public Release create(Release release, List<ReleaseVersion> versions) {
        ReleaseEntity e = new ReleaseEntity();
        e.setId(release.id());
        e.setServiceId(release.serviceId());
        e.setSeq(release.seq());
        e.setStrategy(release.strategy());
        e.setStatus(release.status().name());
        e.setDeploymentId(release.deploymentId());
        e.setStatusReason(release.statusReason());
        e.setStatusMessage(release.statusMessage());
        e.setStartedAt(toLdt(release.startedAt()));
        e.setFinishedAt(toLdt(release.finishedAt()));
        e.setCreatedBy(null);
        e.setRolledBackFromReleaseId(release.rolledBackFromReleaseId());
        releaseMapper.insert(e);

        for (ReleaseVersion v : versions) {
            ReleaseVersionEntity ve = new ReleaseVersionEntity();
            ve.setId(v.id() != null && !v.id().isBlank() ? v.id() : UUID.randomUUID().toString());
            ve.setReleaseId(release.id());
            ve.setVersionName(v.versionName());
            ve.setImage(v.image());
            ve.setReplicas(v.replicas());
            ve.setRequestsCpu(v.requestsCpu());
            ve.setRequestsMemory(v.requestsMemory());
            ve.setLimitsCpu(v.limitsCpu());
            ve.setLimitsMemory(v.limitsMemory());
            releaseVersionMapper.insert(ve);
        }

        return release;
    }

    @Override
    @Transactional
    public void updateStatus(String releaseId, ReleaseStatus status, String deploymentId, String statusReason, String statusMessage) {
        boolean isTerminal = status == ReleaseStatus.SUCCEEDED || status == ReleaseStatus.FAILED || status == ReleaseStatus.ROLLED_BACK;
        LambdaUpdateWrapper<ReleaseEntity> update = new LambdaUpdateWrapper<ReleaseEntity>()
                .eq(ReleaseEntity::getId, releaseId)
                .set(ReleaseEntity::getStatus, status.name())
                .set(ReleaseEntity::getDeploymentId, deploymentId)
                .set(ReleaseEntity::getStatusReason, statusReason)
                .set(ReleaseEntity::getStatusMessage, statusMessage)
                .setSql("started_at = COALESCE(started_at, NOW())");
        if (isTerminal) {
            update.setSql("finished_at = COALESCE(finished_at, NOW())");
        }
        releaseMapper.update(null, update);
    }

    @Override
    @Transactional
    public long nextSeq(String serviceId) {
        ServiceReleaseSeqEntity row = serviceReleaseSeqMapper.selectForUpdate(serviceId);
        if (row == null) {
            ServiceReleaseSeqEntity n = new ServiceReleaseSeqEntity();
            n.setServiceId(serviceId);
            n.setNextSeq(2L);
            serviceReleaseSeqMapper.insert(n);
            return 1L;
        }
        long current = row.getNextSeq() != null ? row.getNextSeq() : 1L;
        row.setNextSeq(current + 1);
        serviceReleaseSeqMapper.updateById(row);
        return current;
    }

    @Override
    public Optional<Release> findById(String releaseId) {
        ReleaseEntity e = releaseMapper.selectById(releaseId);
        return Optional.ofNullable(e).map(this::toDomain);
    }

    @Override
    public List<Release> listByServiceId(String serviceId) {
        List<ReleaseEntity> list = releaseMapper.selectList(new LambdaQueryWrapper<ReleaseEntity>()
                .eq(ReleaseEntity::getServiceId, serviceId)
                .orderByDesc(ReleaseEntity::getSeq));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Release> findLatestSucceeded(String serviceId) {
        ReleaseEntity e = releaseMapper.selectOne(new LambdaQueryWrapper<ReleaseEntity>()
                .eq(ReleaseEntity::getServiceId, serviceId)
                .eq(ReleaseEntity::getStatus, ReleaseStatus.SUCCEEDED.name())
                .orderByDesc(ReleaseEntity::getSeq)
                .last("LIMIT 1"));
        return Optional.ofNullable(e).map(this::toDomain);
    }

    @Override
    public List<ReleaseVersion> findVersionsByReleaseId(String releaseId) {
        List<ReleaseVersionEntity> list = releaseVersionMapper.selectList(
                new LambdaQueryWrapper<ReleaseVersionEntity>()
                        .eq(ReleaseVersionEntity::getReleaseId, releaseId));
        return list.stream().map(this::toVersionDomain).toList();
    }

    private ReleaseVersion toVersionDomain(ReleaseVersionEntity e) {
        return new ReleaseVersion(
                e.getId(),
                e.getReleaseId(),
                e.getVersionName(),
                e.getImage(),
                e.getReplicas() != null ? e.getReplicas() : 1,
                e.getRequestsCpu(),
                e.getRequestsMemory(),
                e.getLimitsCpu(),
                e.getLimitsMemory()
        );
    }

    private Release toDomain(ReleaseEntity e) {
        return new Release(
                e.getId(),
                e.getServiceId(),
                e.getSeq() != null ? e.getSeq() : 0L,
                e.getStrategy(),
                ReleaseStatus.valueOf(e.getStatus()),
                e.getDeploymentId(),
                e.getStatusReason(),
                e.getStatusMessage(),
                toInstant(e.getStartedAt()),
                toInstant(e.getFinishedAt()),
                e.getRolledBackFromReleaseId()
        );
    }

    private static LocalDateTime toLdt(Instant instant) {
        if (instant == null) return null;
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }

    private static Instant toInstant(LocalDateTime ldt) {
        if (ldt == null) return null;
        return ldt.atZone(ZoneId.systemDefault()).toInstant();
    }
}
