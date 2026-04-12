package com.csm.paas.application.service;

import com.csm.paas.domain.namespace.Namespace;
import com.csm.paas.domain.namespace.NamespaceRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NamespaceAppService {

    private final NamespaceRepository namespaceRepository;

    public NamespaceAppService(NamespaceRepository namespaceRepository) {
        this.namespaceRepository = namespaceRepository;
    }

    public Namespace createNamespace(Namespace namespace) {
        if (namespaceRepository.findByName(namespace.getName()).isPresent()) {
            throw new IllegalArgumentException("Namespace already exists: " + namespace.getName());
        }
        return namespaceRepository.save(namespace);
    }

    public List<Namespace> listNamespaces() {
        return namespaceRepository.findAll();
    }

    public Namespace getNamespace(String name) {
        return namespaceRepository.findByName(name)
                .orElseThrow(() -> new NamespaceNotFoundException("Namespace not found: " + name));
    }

    public void deleteNamespace(String name) {
        if (namespaceRepository.findByName(name).isEmpty()) {
            throw new NamespaceNotFoundException("Namespace not found: " + name);
        }
        namespaceRepository.delete(name);
    }
}
