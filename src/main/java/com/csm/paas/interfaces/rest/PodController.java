package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.PodAppService;
import com.csm.paas.domain.pod.K8sPod;
import com.csm.paas.interfaces.rest.dto.PodResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/pods")
public class PodController {

    private final PodAppService podAppService;

    public PodController(PodAppService podAppService) {
        this.podAppService = podAppService;
    }

    @GetMapping
    public Result<List<PodResponse>> listPods(
            @PathVariable String namespace,
            @RequestParam(required = false) Map<String, String> labels
    ) {
        List<K8sPod> pods = podAppService.listPods(namespace, labels);
        List<PodResponse> list = pods.stream().map(PodResponse::from).collect(Collectors.toList());
        return Result.success(list);
    }

    @GetMapping("/{name}")
    public Result<PodResponse> getPod(@PathVariable String namespace, @PathVariable String name) {
        K8sPod pod = podAppService.getPod(namespace, name);
        return Result.success(PodResponse.from(pod));
    }

    @DeleteMapping("/{name}")
    public Result<Void> deletePod(@PathVariable String namespace, @PathVariable String name) {
        podAppService.deletePod(namespace, name);
        return Result.success(null);
    }

    @GetMapping("/{name}/terminal")
    public Result<String> getTerminalUrl(
            @PathVariable String namespace,
            @PathVariable String name,
            HttpServletRequest request
    ) {
        return Result.success(WebSocketUrlBuilder.buildTerminalUrl(request, namespace, name));
    }

    @GetMapping("/{name}/logs")
    public Result<String> getLogs(
            @PathVariable String namespace,
            @PathVariable String name,
            @RequestParam(defaultValue = "100") int tailLines
    ) {
        String logs = podAppService.getPodLogs(namespace, name, tailLines);
        return Result.success(logs);
    }
}
