package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.NodeAppService;
import com.csm.paas.domain.node.K8sNode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/nodes")
public class NodeController {

    private final NodeAppService nodeAppService;

    public NodeController(NodeAppService nodeAppService) {
        this.nodeAppService = nodeAppService;
    }

    @GetMapping
    public Result<List<K8sNode>> listNodes() {
        return Result.success(nodeAppService.listNodes());
    }

    @PostMapping("/{name}/cordon")
    public Result<Void> cordonNode(@PathVariable String name) {
        nodeAppService.cordonNode(name);
        return Result.success();
    }

    @PostMapping("/{name}/uncordon")
    public Result<Void> uncordonNode(@PathVariable String name) {
        nodeAppService.uncordonNode(name);
        return Result.success();
    }
}
