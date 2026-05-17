package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.NodeAppService;
import com.csm.paas.interfaces.rest.dto.NodeResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/nodes")
public class NodeController {

    private final NodeAppService nodeAppService;

    public NodeController(NodeAppService nodeAppService) {
        this.nodeAppService = nodeAppService;
    }

    @GetMapping
    public Result<List<NodeResponse>> listNodes() {
        List<NodeResponse> list = nodeAppService.listNodes().stream()
                .map(NodeResponse::from)
                .collect(Collectors.toList());
        return Result.success(list);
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
