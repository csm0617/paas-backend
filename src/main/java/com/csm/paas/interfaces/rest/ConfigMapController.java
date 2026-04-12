package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.ConfigMapAppService;
import com.csm.paas.domain.configmap.K8sConfigMap;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/configmaps")
public class ConfigMapController {

    private final ConfigMapAppService configMapAppService;

    public ConfigMapController(ConfigMapAppService configMapAppService) {
        this.configMapAppService = configMapAppService;
    }

    @GetMapping
    public Result<List<K8sConfigMap>> list(@PathVariable String namespace) {
        return Result.success(configMapAppService.listConfigMaps(namespace));
    }

    @GetMapping("/{name}")
    public Result<K8sConfigMap> get(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(configMapAppService.getConfigMap(namespace, name));
    }

    @PostMapping
    public Result<K8sConfigMap> create(@PathVariable String namespace, @RequestBody K8sConfigMap configMap) {
        return Result.success(configMapAppService.createConfigMap(namespace, configMap));
    }

    @PutMapping("/{name}")
    public Result<K8sConfigMap> update(@PathVariable String namespace, @PathVariable String name, @RequestBody K8sConfigMap configMap) {
        configMap.setName(name);
        return Result.success(configMapAppService.updateConfigMap(namespace, configMap));
    }

    @DeleteMapping("/{name}")
    public Result<Void> delete(@PathVariable String namespace, @PathVariable String name) {
        configMapAppService.deleteConfigMap(namespace, name);
        return Result.success();
    }
}
