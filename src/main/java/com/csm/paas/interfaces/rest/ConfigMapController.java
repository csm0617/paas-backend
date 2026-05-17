package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.ConfigMapAppService;
import com.csm.paas.domain.configmap.K8sConfigMap;
import com.csm.paas.interfaces.rest.dto.ConfigMapResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/configmaps")
public class ConfigMapController {

    private final ConfigMapAppService configMapAppService;

    public ConfigMapController(ConfigMapAppService configMapAppService) {
        this.configMapAppService = configMapAppService;
    }

    @GetMapping
    public Result<List<ConfigMapResponse>> list(@PathVariable String namespace) {
        List<ConfigMapResponse> list = configMapAppService.listConfigMaps(namespace).stream()
                .map(ConfigMapResponse::from)
                .collect(Collectors.toList());
        return Result.success(list);
    }

    @GetMapping("/{name}")
    public Result<ConfigMapResponse> get(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(ConfigMapResponse.from(configMapAppService.getConfigMap(namespace, name)));
    }

    @PostMapping
    public Result<ConfigMapResponse> create(@PathVariable String namespace, @Valid @RequestBody K8sConfigMap configMap) {
        return Result.success(ConfigMapResponse.from(configMapAppService.createConfigMap(namespace, configMap)));
    }

    @PutMapping("/{name}")
    public Result<ConfigMapResponse> update(@PathVariable String namespace, @PathVariable String name, @RequestBody K8sConfigMap configMap) {
        configMap.setName(name);
        return Result.success(ConfigMapResponse.from(configMapAppService.updateConfigMap(namespace, configMap)));
    }

    @DeleteMapping("/{name}")
    public Result<Void> delete(@PathVariable String namespace, @PathVariable String name) {
        configMapAppService.deleteConfigMap(namespace, name);
        return Result.success();
    }
}
