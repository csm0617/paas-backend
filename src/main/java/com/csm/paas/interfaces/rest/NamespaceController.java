package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.NamespaceAppService;
import com.csm.paas.domain.namespace.Namespace;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/namespaces")
public class NamespaceController {

    private final NamespaceAppService namespaceAppService;

    public NamespaceController(NamespaceAppService namespaceAppService) {
        this.namespaceAppService = namespaceAppService;
    }

    @GetMapping("/")
    public Result<List<Namespace>> listNamespaces() {
        return Result.success(namespaceAppService.listNamespaces());
    }

    @GetMapping("/{name}")
    public Result<Namespace> getNamespace(@PathVariable String name) {
        return Result.success(namespaceAppService.getNamespace(name));
    }

    @PostMapping("/")
    public Result<Namespace> createNamespace(@RequestBody CreateNamespaceRequest request) {
        Namespace namespace = new Namespace(
                request.name(),
                null, // Status is typically set by the system/k8s
                request.labels(),
                request.resourceQuotaSpec(),
                request.limitRangeSpec(),
                request.networkPolicySpec()
        );
        Namespace created = namespaceAppService.createNamespace(namespace);
        return Result.success(created);
    }

    @DeleteMapping("/{name}")
    public Result<Void> deleteNamespace(@PathVariable String name) {
        namespaceAppService.deleteNamespace(name);
        return Result.success();
    }
}
