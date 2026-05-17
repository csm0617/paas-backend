package com.csm.paas.interfaces.rest.vnext;

import com.csm.paas.application.service.ServiceAppService;
import com.csm.paas.domain.release.Release;
import com.csm.paas.domain.release.ReleaseVersion;
import com.csm.paas.domain.service.ServiceDefinition;
import com.csm.paas.domain.service.ServicePort;
import com.csm.paas.interfaces.rest.Result;
import com.csm.paas.interfaces.rest.vnext.dto.CreateReleaseRequest;
import com.csm.paas.interfaces.rest.vnext.dto.CreateServiceRequest;
import io.fabric8.kubernetes.api.model.Pod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/vNext/namespaces/{namespace}/services")
public class ServiceVNextController {

    private final ServiceAppService serviceAppService;

    public ServiceVNextController(ServiceAppService serviceAppService) {
        this.serviceAppService = serviceAppService;
    }

    @PostMapping
    public Result<ServiceDefinition> create(@PathVariable String namespace, @Valid @RequestBody CreateServiceRequest request) {
        List<ServicePort> ports = request.getPorts().stream()
                .map(p -> new ServicePort(p.getPort(), p.getProtocol()))
                .toList();
        ServiceDefinition created = serviceAppService.create(
                namespace, request.getName(), request.getDescription(),
                request.getProtocol(), ports);
        return Result.success(created);
    }

    @GetMapping
    public Result<List<ServiceDefinition>> list(@PathVariable String namespace) {
        return Result.success(serviceAppService.listByNamespace(namespace));
    }

    @GetMapping("/{name}")
    public Result<ServiceDefinition> get(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(serviceAppService.get(namespace, name));
    }

    @DeleteMapping("/{name}")
    public Result<Void> delete(@PathVariable String namespace, @PathVariable String name) {
        serviceAppService.delete(namespace, name);
        return Result.success(null);
    }

    @PostMapping("/{name}/deploy")
    public Result<Release> deploy(@PathVariable String namespace, @PathVariable String name,
                                  @Valid @RequestBody CreateReleaseRequest request) {
        List<ReleaseVersion> versions = request.getVersions().stream()
                .map(v -> new ReleaseVersion(
                        UUID.randomUUID().toString(), null,
                        v.getVersionName(), v.getImage(),
                        v.getReplicas() != null ? v.getReplicas() : 1,
                        v.getRequestsCpu(), v.getRequestsMemory(),
                        v.getLimitsCpu(), v.getLimitsMemory()))
                .toList();
        Release release = serviceAppService.deployRelease(namespace, name, request.getStrategy(), versions);
        return Result.success(release);
    }

    @PostMapping("/{name}/rollback")
    public Result<Release> rollback(@PathVariable String namespace, @PathVariable String name) {
        Release release = serviceAppService.rollback(namespace, name);
        return Result.success(release);
    }

    @PostMapping("/{name}/scale")
    public Result<Void> scale(@PathVariable String namespace, @PathVariable String name,
                              @Valid @RequestBody ScaleRequest request) {
        serviceAppService.scale(namespace, name, request.replicas());
        return Result.success(null);
    }

    @PostMapping("/{name}/stop")
    public Result<Void> stop(@PathVariable String namespace, @PathVariable String name) {
        serviceAppService.stop(namespace, name);
        return Result.success(null);
    }

    @PostMapping("/{name}/start")
    public Result<Void> start(@PathVariable String namespace, @PathVariable String name) {
        serviceAppService.start(namespace, name);
        return Result.success(null);
    }

    @PostMapping("/{name}/restart")
    public Result<Void> restart(@PathVariable String namespace, @PathVariable String name) {
        serviceAppService.restart(namespace, name);
        return Result.success(null);
    }

    @GetMapping("/{name}/pods")
    public Result<List<Pod>> getPods(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(serviceAppService.getPods(namespace, name));
    }

    record ScaleRequest(@NotBlank @Min(0) @Max(1000) int replicas) {}
}
