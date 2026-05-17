package com.csm.paas.infrastructure.mysql;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csm.paas.domain.entry.Entry;
import com.csm.paas.domain.entry.EntryRepository;
import com.csm.paas.infrastructure.mysql.entity.EntryEntity;
import com.csm.paas.infrastructure.mysql.mapper.EntryMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MybatisPlusEntryRepository implements EntryRepository {

    private final EntryMapper entryMapper;

    public MybatisPlusEntryRepository(EntryMapper entryMapper) {
        this.entryMapper = entryMapper;
    }

    @Override
    public Entry create(Entry entry) {
        EntryEntity e = toEntity(entry);
        entryMapper.insert(e);
        return entry;
    }

    @Override
    public Optional<Entry> findById(String id) {
        EntryEntity e = entryMapper.selectById(id);
        return Optional.ofNullable(e).map(this::toDomain);
    }

    @Override
    public List<Entry> findByServiceId(String serviceId) {
        List<EntryEntity> list = entryMapper.selectList(
                new LambdaQueryWrapper<EntryEntity>()
                        .eq(EntryEntity::getServiceId, serviceId));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public List<Entry> findByNamespace(String namespace) {
        List<EntryEntity> list = entryMapper.selectList(
                new LambdaQueryWrapper<EntryEntity>()
                        .eq(EntryEntity::getNamespace, namespace));
        return list.stream().map(this::toDomain).toList();
    }

    @Override
    public List<Entry> listAll() {
        return entryMapper.selectList(null).stream().map(this::toDomain).toList();
    }

    @Override
    public void update(Entry entry) {
        EntryEntity e = toEntity(entry);
        entryMapper.updateById(e);
    }

    @Override
    public void delete(String id) {
        entryMapper.deleteById(id);
    }

    private EntryEntity toEntity(Entry d) {
        EntryEntity e = new EntryEntity();
        e.setId(d.id());
        e.setServiceId(d.serviceId());
        e.setNamespace(d.namespace());
        e.setName(d.name());
        e.setHost(d.host());
        e.setPath(d.path());
        e.setPort(d.port());
        e.setProtocol(d.protocol());
        e.setTls(d.tls());
        e.setEnabled(d.enabled());
        e.setCreatedBy(d.createdBy());
        return e;
    }

    private Entry toDomain(EntryEntity e) {
        return new Entry(
                e.getId(), e.getServiceId(), e.getNamespace(), e.getName(),
                e.getHost(), e.getPath() != null ? e.getPath() : "/",
                e.getPort() != null ? e.getPort() : 80,
                e.getProtocol() != null ? e.getProtocol() : "HTTP",
                e.getTls() != null ? e.getTls() : false,
                e.getEnabled() != null ? e.getEnabled() : true,
                e.getCreatedBy()
        );
    }
}
