package com.csm.paas.interfaces.rest.vnext;

import com.csm.paas.application.service.EntryAppService;
import com.csm.paas.domain.entry.Entry;
import com.csm.paas.interfaces.rest.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vNext/entries")
public class EntryController {

    private final EntryAppService entryAppService;

    public EntryController(EntryAppService entryAppService) {
        this.entryAppService = entryAppService;
    }

    @GetMapping
    public Result<List<Entry>> listAll() {
        return Result.success(entryAppService.listAll());
    }

    @GetMapping("/{id}")
    public Result<Entry> get(@PathVariable String id) {
        return Result.success(entryAppService.get(id));
    }

    @PostMapping
    public Result<Entry> create(@Valid @RequestBody CreateEntryRequest request) {
        Entry entry = entryAppService.create(
                request.serviceId(), request.namespace(), request.name(),
                request.host(), request.path(), request.port(),
                request.protocol(), request.tls());
        return Result.success(entry);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable String id) {
        entryAppService.delete(id);
        return Result.success(null);
    }

    @PostMapping("/{id}/toggle")
    public Result<Void> toggle(@PathVariable String id, @Valid @RequestBody ToggleRequest request) {
        entryAppService.toggle(id, request.enabled());
        return Result.success(null);
    }

    record CreateEntryRequest(
            @NotBlank String serviceId,
            @NotBlank String namespace,
            @NotBlank String name,
            @NotBlank String host,
            @NotBlank String path,
            @Min(1) @Max(65535) int port,
            @NotBlank String protocol,
            boolean tls
    ) {}

    record ToggleRequest(boolean enabled) {}
}
