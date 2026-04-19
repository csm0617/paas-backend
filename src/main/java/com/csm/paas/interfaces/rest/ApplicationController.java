package com.csm.paas.interfaces.rest;


import com.csm.paas.application.service.ApplicationAppService;
import com.csm.paas.application.service.DeployCommand;
import com.csm.paas.domain.application.Application;
import com.csm.paas.domain.application.ApplicationRepository;
import com.csm.paas.domain.application.DeploymentId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationAppService appService;
    private final ApplicationRepository repository;

    public ApplicationController(ApplicationAppService appService, ApplicationRepository repository) {
        this.appService = appService;
        this.repository = repository;
    }

    @PostMapping("/deployments")
    public Result<DeploymentId> deploy(@Valid @RequestBody DeployCommand command) {
        DeploymentId id = appService.deploy(command);
        return Result.success(id);
    }

    @PutMapping("/deployments/{namespace}/{name}/scale")
    public Result<Void> scale(@PathVariable String namespace, @PathVariable String name, @RequestParam int replicas) {
        appService.scale(namespace, name, replicas);
        return Result.success();
    }

    @PutMapping("/deployments/{namespace}/{name}/{serviceName}/{workloadName}/scale")
    public Result<Void> scaleWorkload(@PathVariable String namespace, @PathVariable String name, @PathVariable String serviceName, @PathVariable String workloadName, @RequestParam int replicas) {
        appService.scaleWorkload(namespace, name, serviceName, workloadName, replicas);
        return Result.success();
    }

    @PutMapping("/deployments/{namespace}/{name}/image")
    public Result<Void> updateImage(@PathVariable String namespace, @PathVariable String name, @RequestParam String image) {
        appService.updateImage(namespace, name, image);
        return Result.success();
    }

    @PutMapping("/deployments/{namespace}/{name}/{serviceName}/{workloadName}/image")
    public Result<Void> updateWorkloadImage(@PathVariable String namespace, @PathVariable String name, @PathVariable String serviceName, @PathVariable String workloadName, @RequestParam String image) {
        appService.updateWorkloadImage(namespace, name, serviceName, workloadName, image);
        return Result.success();
    }

    @DeleteMapping("/deployments/{namespace}/{name}")
    public Result<Void> delete(@PathVariable String namespace, @PathVariable String name) {
        appService.delete(namespace, name);
        return Result.success();
    }

    @PostMapping("/deployments/{namespace}/{name}/stop")
    public Result<Void> stop(@PathVariable String namespace, @PathVariable String name) {
        appService.stop(namespace, name);
        return Result.success();
    }

    @PostMapping("/deployments/{namespace}/{name}/start")
    public Result<Void> start(@PathVariable String namespace, @PathVariable String name) {
        appService.start(namespace, name);
        return Result.success();
    }

    @PostMapping("/deployments/{namespace}/{name}/restart")
    public Result<Void> restart(@PathVariable String namespace, @PathVariable String name) {
        appService.restart(namespace, name);
        return Result.success();
    }

    @PostMapping("/deployments/{namespace}/{name}/{serviceName}/{workloadName}/restart")
    public Result<Void> restartWorkload(@PathVariable String namespace, @PathVariable String name, @PathVariable String serviceName, @PathVariable String workloadName) {
        appService.restartWorkload(namespace, name, serviceName, workloadName);
        return Result.success();
    }

    @PostMapping("/deployments/{namespace}/{name}/rollback")
    public Result<Void> rollback(@PathVariable String namespace, @PathVariable String name) {
        appService.rollback(namespace, name);
        return Result.success();
    }

    @PostMapping("/deployments/{namespace}/{name}/{serviceName}/{workloadName}/rollback")
    public Result<Void> rollbackWorkload(@PathVariable String namespace, @PathVariable String name, @PathVariable String serviceName, @PathVariable String workloadName) {
        appService.rollbackWorkload(namespace, name, serviceName, workloadName);
        return Result.success();
    }

    @GetMapping("/deployments/{namespace}")
    public Result<List<Map<String, Object>>> list(@PathVariable String namespace) {
        List<Application> deployments = repository.findByNamespace(namespace);
        List<Map<String, Object>> result = deployments.stream().map(d -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", "legacy-id"); // Application doesn't have id anymore, using placeholder
            item.put("name", d.name());
            item.put("namespace", d.namespace());
            item.put("services", d.services()); // Return full services tree
            // Legacy fallback fields for UI compatibility
            if (!d.services().isEmpty()) {
                var svc = d.services().get(0);
                if (!svc.containers().isEmpty()) {
                    item.put("image", svc.containers().get(0).image());
                }
                item.put("replicas", svc.scaling().minReplicas());
                item.put("status", svc.status().name());
            }
            return item;
        }).collect(Collectors.toList());
        return Result.success(result);
    }
    
    @GetMapping("/deployments/{namespace}/{name}/yaml")
    public Result<String> getYaml(@PathVariable String namespace, @PathVariable String name) {
        String yaml = appService.getApplicationYaml(namespace, name);
        return Result.success(yaml);
    }

    @GetMapping("/deployments/{namespace}/{name}/{serviceName}/{workloadName}/yaml")
    public Result<String> getWorkloadYaml(@PathVariable String namespace, @PathVariable String name, @PathVariable String serviceName, @PathVariable String workloadName) {
        return Result.success(appService.getWorkloadYaml(namespace, name, serviceName, workloadName));
    }
    
    @GetMapping("/deployments/{namespace}/{name}/logs")
    public Result<String> getLogs(@PathVariable String namespace, @PathVariable String name, @RequestParam(defaultValue = "100") int tailLines) {
        String logs = appService.getApplicationLogs(namespace, name, tailLines);
        return Result.success(logs);
    }
    
    @GetMapping("/deployments/{namespace}/{name}/terminal")
    public Result<String> getTerminalUrl(
            @PathVariable String namespace,
            @PathVariable String name,
            @RequestParam String podName,
            HttpServletRequest request
    ) {
        String scheme = request.isSecure() ? "wss" : "ws";
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean isDefaultPort = ("ws".equals(scheme) && port == 80) || ("wss".equals(scheme) && port == 443);
        String portPart = isDefaultPort ? "" : ":" + port;
        return Result.success(String.format("%s://%s%s/api/v1/ws/pods/terminal/%s/%s", scheme, host, portPart, namespace, podName));
    }

    @GetMapping("/ports/check-nodeport")
    public Result<Boolean> checkNodePort(@RequestParam int port) {
        boolean available = appService.isNodePortAvailable(port);
        return Result.success(available);
    }
}
