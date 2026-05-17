package com.csm.paas.domain.entry;

import java.util.List;
import java.util.Optional;

public interface EntryRepository {
    Entry create(Entry entry);
    Optional<Entry> findById(String id);
    List<Entry> findByServiceId(String serviceId);
    List<Entry> findByNamespace(String namespace);
    List<Entry> listAll();
    void update(Entry entry);
    void delete(String id);
}
