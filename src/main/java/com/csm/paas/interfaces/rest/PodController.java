package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.PodAppService;
import com.csm.paas.domain.pod.Pod;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/pods")
public class PodController {

    private final PodAppService podAppService;

    public PodController(PodAppService podAppService) {
        this.podAppService = podAppService;
    }

    @GetMapping
    public Result<List<Pod>> listPods(
            @PathVariable String namespace,
            @RequestParam(required = false) java.util.Map<String, String> labels
    ) {
        // Since Spring Boot maps all query params to the Map when using @RequestParam Map<String, String>,
        // we might want to filter out framework/unrelated query params if needed, but for now we pass it directly.
        List<Pod> pods = podAppService.listPods(namespace, labels);
        return Result.success(pods);
    }

    @GetMapping("/{name}")
    public Result<Pod> getPod(@PathVariable String namespace, @PathVariable String name) {
        Pod pod = podAppService.getPod(namespace, name);
        return Result.success(pod);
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
        String scheme = request.isSecure() ? "wss" : "ws";
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean isDefaultPort = ("ws".equals(scheme) && port == 80) || ("wss".equals(scheme) && port == 443);
        String portPart = isDefaultPort ? "" : ":" + port;
        return Result.success(String.format("%s://%s%s/api/v1/ws/pods/terminal/%s/%s", scheme, host, portPart, namespace, name));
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