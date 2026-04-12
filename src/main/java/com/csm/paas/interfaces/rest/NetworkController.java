package com.csm.paas.interfaces.rest;

import com.csm.paas.application.dto.CreateIngressCommand;
import com.csm.paas.application.dto.CreateServiceCommand;
import com.csm.paas.application.service.NetworkAppService;
import com.csm.paas.domain.network.K8sIngress;
import com.csm.paas.domain.network.K8sService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}")
public class NetworkController {

    private final NetworkAppService networkAppService;

    public NetworkController(NetworkAppService networkAppService) {
        this.networkAppService = networkAppService;
    }

    @GetMapping("/services")
    public Result<List<K8sService>> listServices(@PathVariable String namespace) {
        List<K8sService> services = networkAppService.listServices(namespace);
        return Result.success(services);
    }

    @GetMapping("/services/{name}")
    public Result<K8sService> getService(@PathVariable String namespace, @PathVariable String name) {
        K8sService service = networkAppService.getService(namespace, name);
        return Result.success(service);
    }

    @PostMapping("/services")
    public Result<K8sService> createService(@PathVariable String namespace, @RequestBody CreateServiceCommand command) {
        K8sService service = networkAppService.createService(namespace, command);
        return Result.success(service);
    }

    @DeleteMapping("/services/{name}")
    public Result<Void> deleteService(@PathVariable String namespace, @PathVariable String name) {
        networkAppService.deleteService(namespace, name);
        return Result.success(null);
    }

    @GetMapping("/ingresses")
    public Result<List<K8sIngress>> listIngresses(@PathVariable String namespace) {
        List<K8sIngress> ingresses = networkAppService.listIngresses(namespace);
        return Result.success(ingresses);
    }

    @GetMapping("/ingresses/{name}")
    public Result<K8sIngress> getIngress(@PathVariable String namespace, @PathVariable String name) {
        K8sIngress ingress = networkAppService.getIngress(namespace, name);
        return Result.success(ingress);
    }

    @PostMapping("/ingresses")
    public Result<K8sIngress> createIngress(@PathVariable String namespace, @RequestBody CreateIngressCommand command) {
        K8sIngress ingress = networkAppService.createIngress(namespace, command);
        return Result.success(ingress);
    }

    @DeleteMapping("/ingresses/{name}")
    public Result<Void> deleteIngress(@PathVariable String namespace, @PathVariable String name) {
        networkAppService.deleteIngress(namespace, name);
        return Result.success(null);
    }
}
