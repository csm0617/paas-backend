package com.csm.paas.interfaces.rest;

import com.csm.paas.application.dto.CreateIngressCommand;
import com.csm.paas.application.dto.CreateServiceCommand;
import com.csm.paas.application.service.NetworkAppService;
import com.csm.paas.domain.network.K8sIngress;
import com.csm.paas.domain.network.K8sService;
import com.csm.paas.interfaces.rest.dto.IngressResponse;
import com.csm.paas.interfaces.rest.dto.ServiceResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}")
public class NetworkController {

    private final NetworkAppService networkAppService;

    public NetworkController(NetworkAppService networkAppService) {
        this.networkAppService = networkAppService;
    }

    @GetMapping("/services")
    public Result<List<ServiceResponse>> listServices(@PathVariable String namespace) {
        List<K8sService> services = networkAppService.listServices(namespace);
        List<ServiceResponse> list = services.stream().map(ServiceResponse::from).collect(Collectors.toList());
        return Result.success(list);
    }

    @GetMapping("/services/{name}")
    public Result<ServiceResponse> getService(@PathVariable String namespace, @PathVariable String name) {
        K8sService service = networkAppService.getService(namespace, name);
        return Result.success(ServiceResponse.from(service));
    }

    @PostMapping("/services")
    public Result<ServiceResponse> createService(@PathVariable String namespace, @RequestBody CreateServiceCommand command) {
        K8sService service = networkAppService.createService(namespace, command);
        return Result.success(ServiceResponse.from(service));
    }

    @DeleteMapping("/services/{name}")
    public Result<Void> deleteService(@PathVariable String namespace, @PathVariable String name) {
        networkAppService.deleteService(namespace, name);
        return Result.success(null);
    }

    @GetMapping("/ingresses")
    public Result<List<IngressResponse>> listIngresses(@PathVariable String namespace) {
        List<K8sIngress> ingresses = networkAppService.listIngresses(namespace);
        List<IngressResponse> list = ingresses.stream().map(IngressResponse::from).collect(Collectors.toList());
        return Result.success(list);
    }

    @GetMapping("/ingresses/{name}")
    public Result<IngressResponse> getIngress(@PathVariable String namespace, @PathVariable String name) {
        K8sIngress ingress = networkAppService.getIngress(namespace, name);
        return Result.success(IngressResponse.from(ingress));
    }

    @PostMapping("/ingresses")
    public Result<IngressResponse> createIngress(@PathVariable String namespace, @RequestBody CreateIngressCommand command) {
        K8sIngress ingress = networkAppService.createIngress(namespace, command);
        return Result.success(IngressResponse.from(ingress));
    }

    @DeleteMapping("/ingresses/{name}")
    public Result<Void> deleteIngress(@PathVariable String namespace, @PathVariable String name) {
        networkAppService.deleteIngress(namespace, name);
        return Result.success(null);
    }
}
