package com.csm.paas.interfaces.rest.vnext;

import com.csm.paas.application.service.MonitorAppService;
import com.csm.paas.application.service.MonitorAppService.NamespaceMetricsResult;
import com.csm.paas.application.service.MonitorAppService.PodMetricsResult;
import com.csm.paas.interfaces.rest.Result;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vNext/monitor")
public class MonitorController {

    private final MonitorAppService monitorAppService;

    public MonitorController(MonitorAppService monitorAppService) {
        this.monitorAppService = monitorAppService;
    }

    @GetMapping("/namespaces/{namespace}/pods")
    public Result<PodMetricsResult> getPodMetrics(
            @PathVariable String namespace,
            @RequestParam(required = false) String serviceName) {
        return Result.success(monitorAppService.getPodMetrics(namespace, serviceName));
    }

    @GetMapping("/namespaces/{namespace}/summary")
    public Result<NamespaceMetricsResult> getNamespaceMetrics(@PathVariable String namespace) {
        return Result.success(monitorAppService.getNamespaceMetrics(namespace));
    }
}
