package com.csm.paas.application.service;

import com.csm.paas.domain.pod.K8sPod;
import com.csm.paas.domain.pod.PodRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PodAppService {

    private final PodRepository podRepository;

    public PodAppService(PodRepository podRepository) {
        this.podRepository = podRepository;
    }

    public List<K8sPod> listPods(String namespace, java.util.Map<String, String> labels) {
        if (labels != null && !labels.isEmpty()) {
            return podRepository.findByNamespaceAndLabel(namespace, labels);
        }
        return podRepository.findByNamespace(namespace);
    }

    public K8sPod getPod(String namespace, String name) {
        return podRepository.findByNameAndNamespace(name, namespace)
                .orElseThrow(() -> new PodNotFoundException("Pod not found: " + name + " in namespace " + namespace));
    }

    public void deletePod(String namespace, String name) {
        boolean deleted = podRepository.delete(name, namespace);
        if (!deleted) {
            throw new PodNotFoundException("Pod not found for deletion: " + name + " in namespace " + namespace);
        }
    }

    public String getPodLogs(String namespace, String name, int tailLines) {
        return podRepository.getLogs(name, namespace, tailLines);
    }
}
