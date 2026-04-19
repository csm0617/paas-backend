package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.SecretAppService;
import com.csm.paas.domain.secret.K8sSecret;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/secrets")
public class SecretController {

    private final SecretAppService secretAppService;

    public SecretController(SecretAppService secretAppService) {
        this.secretAppService = secretAppService;
    }

    @GetMapping
    public Result<List<K8sSecret>> list(@PathVariable String namespace) {
        return Result.success(secretAppService.listSecrets(namespace));
    }

    @GetMapping("/{name}")
    public Result<K8sSecret> get(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(secretAppService.getSecret(namespace, name));
    }

    @PostMapping
    public Result<K8sSecret> create(@PathVariable String namespace, @RequestBody K8sSecret secret) {
        return Result.success(secretAppService.createSecret(namespace, secret));
    }

    @PutMapping("/{name}")
    public Result<K8sSecret> update(@PathVariable String namespace, @PathVariable String name, @RequestBody K8sSecret secret) {
        secret.setName(name);
        return Result.success(secretAppService.updateSecret(namespace, secret));
    }

    @DeleteMapping("/{name}")
    public Result<Void> delete(@PathVariable String namespace, @PathVariable String name) {
        secretAppService.deleteSecret(namespace, name);
        return Result.success();
    }
}