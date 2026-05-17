package com.csm.paas.interfaces.rest;

import com.csm.paas.application.dto.CreateDeploymentCommand;
import com.csm.paas.application.service.DeploymentAppService;
import com.csm.paas.domain.deployment.K8sDeployment;
import com.csm.paas.interfaces.rest.dto.DeploymentResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/deployments")
public class DeploymentController {

    private final DeploymentAppService deploymentAppService;

    public DeploymentController(DeploymentAppService deploymentAppService) {
        this.deploymentAppService = deploymentAppService;
    }

    @GetMapping
    public Result<List<DeploymentResponse>> list(@PathVariable String namespace) {
        List<DeploymentResponse> list = deploymentAppService.list(namespace).stream()
                .map(DeploymentResponse::from)
                .collect(Collectors.toList());
        return Result.success(list);
    }

    @GetMapping("/{name}")
    public Result<DeploymentResponse> get(@PathVariable String namespace, @PathVariable String name) {
        K8sDeployment dep = deploymentAppService.get(namespace, name);
        return Result.success(DeploymentResponse.from(dep));
    }

    @PostMapping
    public Result<DeploymentResponse> create(@PathVariable String namespace, @RequestBody CreateDeploymentCommand command) {
        K8sDeployment dep = deploymentAppService.create(namespace, command);
        return Result.success(DeploymentResponse.from(dep));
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
