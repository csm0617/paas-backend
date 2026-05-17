package com.csm.paas.infrastructure.k8s.repository;

import com.csm.paas.domain.node.K8sNode;
import com.csm.paas.domain.node.K8sTaint;
import com.csm.paas.domain.node.NodeRepository;
import io.fabric8.kubernetes.api.model.Node;
import io.fabric8.kubernetes.api.model.NodeAddress;
import io.fabric8.kubernetes.api.model.NodeBuilder;
import io.fabric8.kubernetes.api.model.NodeCondition;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class K8sNodeRepositoryImpl implements NodeRepository {

    private static final Logger log = LoggerFactory.getLogger(K8sNodeRepositoryImpl.class);

    private final KubernetesClient kubernetesClient;

    public K8sNodeRepositoryImpl(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @Override
    public List<K8sNode> listNodes() {
        return kubernetesClient.nodes().list().getItems().stream()
                .map(this::mapToK8sNode)
                .collect(Collectors.toList());
    }

    @Override
    public void cordon(String nodeName) {
        log.info("节点 cordon: {}", nodeName);
        kubernetesClient.nodes().withName(nodeName).edit(n -> new NodeBuilder(n)
                .editSpec()
                .withUnschedulable(true)
                .endSpec()
                .build());
    }

    @Override
    public void uncordon(String nodeName) {
        log.info("节点 uncordon: {}", nodeName);
        kubernetesClient.nodes().withName(nodeName).edit(n -> new NodeBuilder(n)
                .editSpec()
                .withUnschedulable(false)
                .endSpec()
                .build());
    }

    private K8sNode mapToK8sNode(Node node) {
        K8sNode k8sNode = new K8sNode();
        k8sNode.setName(node.getMetadata().getName());

        // Status
        String status = "NotReady";
        if (node.getStatus() != null && node.getStatus().getConditions() != null) {
            for (NodeCondition condition : node.getStatus().getConditions()) {
                if ("Ready".equals(condition.getType()) && "True".equals(condition.getStatus())) {
                    status = "Ready";
                    break;
                }
            }
        }
        k8sNode.setStatus(status);

        // Labels & Roles
        Map<String, String> labels = node.getMetadata().getLabels();
        k8sNode.setLabels(labels);

        List<String> roles = new ArrayList<>();
        if (labels != null) {
            for (String key : labels.keySet()) {
                if (key.startsWith("node-role.kubernetes.io/")) {
                    roles.add(key.substring("node-role.kubernetes.io/".length()));
                }
            }
        }
        k8sNode.setRoles(roles);

        // Node Info
        if (node.getStatus() != null && node.getStatus().getNodeInfo() != null) {
            k8sNode.setKubeletVersion(node.getStatus().getNodeInfo().getKubeletVersion());
            k8sNode.setOsImage(node.getStatus().getNodeInfo().getOsImage());
        }

        // IP Addresses
        if (node.getStatus() != null && node.getStatus().getAddresses() != null) {
            for (NodeAddress address : node.getStatus().getAddresses()) {
                if ("InternalIP".equals(address.getType())) {
                    k8sNode.setInternalIp(address.getAddress());
                } else if ("ExternalIP".equals(address.getType())) {
                    k8sNode.setExternalIp(address.getAddress());
                }
            }
        }

        // Capacity & Allocatable
        if (node.getStatus() != null && node.getStatus().getCapacity() != null) {
            Map<String, io.fabric8.kubernetes.api.model.Quantity> capacity = node.getStatus().getCapacity();
            if (capacity.containsKey("cpu")) k8sNode.setCpuCapacity(capacity.get("cpu").getAmount());
            if (capacity.containsKey("memory")) k8sNode.setMemoryCapacity(capacity.get("memory").getAmount());
            if (capacity.containsKey("pods")) k8sNode.setPodCapacity(capacity.get("pods").getAmount());
        }

        if (node.getStatus() != null && node.getStatus().getAllocatable() != null) {
            Map<String, io.fabric8.kubernetes.api.model.Quantity> allocatable = node.getStatus().getAllocatable();
            if (allocatable.containsKey("cpu")) k8sNode.setCpuAllocatable(allocatable.get("cpu").getAmount());
            if (allocatable.containsKey("memory")) k8sNode.setMemoryAllocatable(allocatable.get("memory").getAmount());
            if (allocatable.containsKey("pods")) k8sNode.setPodAllocatable(allocatable.get("pods").getAmount());
        }

        // Taints
        List<K8sTaint> taints = new ArrayList<>();
        if (node.getSpec() != null && node.getSpec().getTaints() != null) {
            for (io.fabric8.kubernetes.api.model.Taint taint : node.getSpec().getTaints()) {
                taints.add(new K8sTaint(taint.getKey(), taint.getValue(), taint.getEffect()));
            }
        }
        k8sNode.setTaints(taints);

        // Unschedulable
        boolean unschedulable = false;
        if (node.getSpec() != null && node.getSpec().getUnschedulable() != null) {
            unschedulable = node.getSpec().getUnschedulable();
        }
        k8sNode.setUnschedulable(unschedulable);

        return k8sNode;
    }
}
