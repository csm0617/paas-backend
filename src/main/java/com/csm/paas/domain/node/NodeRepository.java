package com.csm.paas.domain.node;

import java.util.List;

public interface NodeRepository {
    List<K8sNode> listNodes();
    void cordon(String nodeName);
    void uncordon(String nodeName);
}
