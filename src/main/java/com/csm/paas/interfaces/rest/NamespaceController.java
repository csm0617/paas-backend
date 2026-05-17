package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.NamespaceAppService;
import com.csm.paas.domain.namespace.Namespace;
import com.csm.paas.interfaces.rest.dto.NamespaceResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/namespaces")
public class NamespaceController {

    private final NamespaceAppService namespaceAppService;

    public NamespaceController(NamespaceAppService namespaceAppService) {
        this.namespaceAppService = namespaceAppService;
    }

    @GetMapping("/")
    public Result<List<NamespaceResponse>> listNamespaces() {
        List<NamespaceResponse> list = namespaceAppService.listNamespaces().stream()
                .map(NamespaceResponse::from)
                .collect(Collectors.toList());
        return Result.success(list);
    }

    @GetMapping("/{name}")
    public Result<NamespaceResponse> getNamespace(@PathVariable String name) {
        return Result.success(NamespaceResponse.from(namespaceAppService.getNamespace(name)));
    }

    @PostMapping("/")
    public Result<NamespaceResponse> createNamespace(@Valid @RequestBody CreateNamespaceRequest request) {
        Namespace namespace = Namespace.create(
                request.name(),
                request.labels(),
                request.resourceQuotaSpec(),
                request.limitRangeSpec(),
                request.networkPolicySpec()
        );
        Namespace created = namespaceAppService.createNamespace(namespace);
        return Result.success(NamespaceResponse.from(created));
    }

    @DeleteMapping("/{name}")
    public Result<Void> deleteNamespace(@PathVariable String name) {
        namespaceAppService.deleteNamespace(name);
        return Result.success();
    }
}
