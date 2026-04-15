package com.csm.paas.interfaces.rest;

import com.csm.paas.application.dto.CreateDeploymentCommand;
import com.csm.paas.application.service.DeploymentAppService;
import com.csm.paas.domain.deployment.K8sDeployment;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/deployments")
public class DeploymentController {

    private final DeploymentAppService deploymentAppService;

    public DeploymentController(DeploymentAppService deploymentAppService) {
        this.deploymentAppService = deploymentAppService;
    }

    @GetMapping
    public Result<List<K8sDeployment>> list(@PathVariable String namespace) {
        return Result.success(deploymentAppService.list(namespace));
    }

    @GetMapping("/{name}")
    public Result<K8sDeployment> get(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(deploymentAppService.get(namespace, name));
    }

    @PostMapping
    public Result<K8sDeployment> create(@PathVariable String namespace, @RequestBody CreateDeploymentCommand command) {
        return Result.success(deploymentAppService.create(namespace, command));
    }

    @DeleteMapping("/{name}")
    public Result<Void> delete(@PathVariable String namespace, @PathVariable String name) {
        deploymentAppService.delete(namespace, name);
        return Result.success();
    }

    @PutMapping("/{name}/scale")
    public Result<Void> scale(@PathVariable String namespace, @PathVariable String name, @RequestParam int replicas) {
        deploymentAppService.scale(namespace, name, replicas);
        return Result.success();
    }

    @PutMapping("/{name}/image")
    public Result<Void> updateImage(@PathVariable String namespace, @PathVariable String name, @RequestParam String image) {
        deploymentAppService.updateImage(namespace, name, image);
        return Result.success();
    }

    @PostMapping("/{name}/restart")
    public Result<Void> restart(@PathVariable String namespace, @PathVariable String name) {
        deploymentAppService.restart(namespace, name);
        return Result.success();
    }
}
