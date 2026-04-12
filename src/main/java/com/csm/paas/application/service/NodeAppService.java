package com.csm.paas.application.service;

import com.csm.paas.domain.node.K8sNode;
import com.csm.paas.domain.node.NodeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NodeAppService {

    private final NodeRepository nodeRepository;

    public NodeAppService(NodeRepository nodeRepository) {
        this.nodeRepository = nodeRepository;
    }

    public List<K8sNode> listNodes() {
        return nodeRepository.listNodes();
    }

    public void cordonNode(String nodeName) {
        nodeRepository.cordon(nodeName);
    }

    public void uncordonNode(String nodeName) {
        nodeRepository.uncordon(nodeName);
    }
}
