package com.csm.paas.infrastructure.mysql;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csm.paas.domain.service.ServiceDefinition;
import com.csm.paas.domain.service.ServicePort;
import com.csm.paas.domain.service.ServiceRepository;
import com.csm.paas.domain.service.ServiceStatus;
import com.csm.paas.infrastructure.mysql.entity.ServiceEntity;
import com.csm.paas.infrastructure.mysql.entity.ServicePortEntity;
import com.csm.paas.infrastructure.mysql.mapper.ServiceMapper;
import com.csm.paas.infrastructure.mysql.mapper.ServicePortMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MybatisPlusServiceRepository implements ServiceRepository {

    private final ServiceMapper serviceMapper;
    private final ServicePortMapper servicePortMapper;

    public MybatisPlusServiceRepository(ServiceMapper serviceMapper, ServicePortMapper servicePortMapper) {
        this.serviceMapper = serviceMapper;
        this.servicePortMapper = servicePortMapper;
    }

    @Override
    @Transactional
    public ServiceDefinition create(ServiceDefinition service) {
        String id = service.id() != null && !service.id().isBlank() ? service.id() : UUID.randomUUID().toString();

        ServiceEntity e = new ServiceEntity();
        e.setId(id);
        e.setNamespace(service.namespace());
        e.setName(service.name());
        e.setDescription(service.description());
        e.setProtocol(service.protocol());
        e.setCurrentVersion(service.currentVersion());
        e.setCurrentImage(service.currentImage());
        e.setDesiredReplicas(service.desiredReplicas());
        e.setCreatedBy(null);
        serviceMapper.insert(e);

        List<ServicePort> ports = service.ports() != null ? service.ports() : List.of();
        for (ServicePort p : ports) {
            ServicePortEntity pe = new ServicePortEntity();
            pe.setId(UUID.randomUUID().toString());
            pe.setServiceId(id);
            pe.setPort(p.port());
            pe.setProtocol(p.protocol());
            servicePortMapper.insert(pe);
        }

        return new ServiceDefinition(id, service.namespace(), service.name(), service.description(), service.protocol(), null, null, 0, ServiceStatus.PENDING, 0, ports);
    }

    @Override
    public Optional<ServiceDefinition> findById(String id) {
        ServiceEntity e = serviceMapper.selectById(id);
        if (e == null) return Optional.empty();
        return Optional.of(toDomain(e));
    }

    @Override
    public Optional<ServiceDefinition> findByNamespaceAndName(String namespace, String name) {
        ServiceEntity e = serviceMapper.selectOne(new LambdaQueryWrapper<ServiceEntity>()
                .eq(ServiceEntity::getNamespace, namespace)
                .eq(ServiceEntity::getName, name));
        if (e == null) return Optional.empty();
        return Optional.of(toDomain(e));
    }

    @Override
    public List<ServiceDefinition> listByNamespace(String namespace) {
        List<ServiceEntity> list = serviceMapper.selectList(new LambdaQueryWrapper<ServiceEntity>()
                .eq(ServiceEntity::getNamespace, namespace)
                .orderByAsc(ServiceEntity::getName));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public List<ServiceDefinition> listAll() {
        List<ServiceEntity> list = serviceMapper.selectList(new LambdaQueryWrapper<ServiceEntity>()
                .orderByAsc(ServiceEntity::getNamespace)
                .orderByAsc(ServiceEntity::getName));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public void updateCurrentRelease(String id, String versionName, String image, int replicas) {
        ServiceEntity e = new ServiceEntity();
        e.setId(id);
        e.setCurrentVersion(versionName);
        e.setCurrentImage(image);
        e.setDesiredReplicas(replicas);
        serviceMapper.updateById(e);
    }

    @Override
    public void delete(String namespace, String name) {
        serviceMapper.delete(new LambdaQueryWrapper<ServiceEntity>()
                .eq(ServiceEntity::getNamespace, namespace)
                .eq(ServiceEntity::getName, name));
    }

    private ServiceDefinition toDomain(ServiceEntity e) {
        List<ServicePortEntity> portEntities = servicePortMapper.selectList(new LambdaQueryWrapper<ServicePortEntity>()
                .eq(ServicePortEntity::getServiceId, e.getId())
                .orderByAsc(ServicePortEntity::getProtocol)
                .orderByAsc(ServicePortEntity::getPort));
        List<ServicePort> ports = portEntities.stream().map(p -> new ServicePort(p.getPort(), p.getProtocol())).toList();
        return new ServiceDefinition(
                e.getId(), e.getNamespace(), e.getName(), e.getDescription(),
                e.getProtocol() != null ? e.getProtocol() : "TCP",
                e.getCurrentVersion(), e.getCurrentImage(),
                e.getDesiredReplicas() != null ? e.getDesiredReplicas() : 0,
                ServiceStatus.PENDING, 0, ports
        );
    }
}
