package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.SecretAppService;
import com.csm.paas.domain.secret.K8sSecret;
import com.csm.paas.interfaces.rest.dto.SecretResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/secrets")
public class SecretController {

    private final SecretAppService secretAppService;

    public SecretController(SecretAppService secretAppService) {
        this.secretAppService = secretAppService;
    }

    @GetMapping
    public Result<List<SecretResponse>> list(@PathVariable String namespace) {
        List<SecretResponse> list = secretAppService.listSecrets(namespace).stream()
                .map(SecretResponse::from)
                .collect(Collectors.toList());
        return Result.success(list);
    }

    @GetMapping("/{name}")
    public Result<SecretResponse> get(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(SecretResponse.from(secretAppService.getSecret(namespace, name)));
    }

    @PostMapping
    public Result<SecretResponse> create(@PathVariable String namespace, @Valid @RequestBody K8sSecret secret) {
        return Result.success(SecretResponse.from(secretAppService.createSecret(namespace, secret)));
    }

    @PutMapping("/{name}")
    public Result<SecretResponse> update(@PathVariable String namespace, @PathVariable String name, @RequestBody K8sSecret secret) {
        secret.setName(name);
        return Result.success(SecretResponse.from(secretAppService.updateSecret(namespace, secret)));
    }

    @DeleteMapping("/{name}")
    public Result<Void> delete(@PathVariable String namespace, @PathVariable String name) {
        secretAppService.deleteSecret(namespace, name);
        return Result.success();
    }
}
