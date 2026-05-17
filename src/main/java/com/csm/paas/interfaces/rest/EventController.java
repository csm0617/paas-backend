package com.csm.paas.interfaces.rest;

import com.csm.paas.application.service.EventAppService;
import com.csm.paas.domain.event.K8sEvent;
import com.csm.paas.interfaces.rest.dto.EventResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/namespaces/{namespace}/events")
public class EventController {

    private final EventAppService eventAppService;

    public EventController(EventAppService eventAppService) {
        this.eventAppService = eventAppService;
    }

    @GetMapping
    public Result<List<EventResponse>> list(
            @PathVariable String namespace,
            @RequestParam(required = false) String involvedObjectKind,
            @RequestParam(required = false) String involvedObjectName,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String reason,
            @RequestParam(required = false) Integer limit
    ) {
        List<K8sEvent> events = eventAppService.list(namespace, involvedObjectKind, involvedObjectName, type, reason, limit);
        List<EventResponse> list = events.stream().map(EventResponse::from).collect(Collectors.toList());
        return Result.success(list);
    }
}
