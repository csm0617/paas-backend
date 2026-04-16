package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.EventAppService;
import com.csm.paas.domain.event.K8sEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/events")
public class EventController {

    private final EventAppService eventAppService;

    public EventController(EventAppService eventAppService) {
        this.eventAppService = eventAppService;
    }

    @GetMapping
    public Result<List<K8sEvent>> list(
            @PathVariable String namespace,
            @RequestParam(required = false) String involvedObjectKind,
            @RequestParam(required = false) String involvedObjectName,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String reason,
            @RequestParam(required = false) Integer limit
    ) {
        return Result.success(eventAppService.list(namespace, involvedObjectKind, involvedObjectName, type, reason, limit));
    }
}
