package com.csm.paas.interfaces.rest.vnext;

import com.csm.paas.application.service.ReleaseAppService;
import com.csm.paas.domain.release.Release;
import com.csm.paas.domain.release.ReleaseVersion;
import com.csm.paas.interfaces.rest.Result;
import org.springframework.web.bind.annotation.*;

import java.util.List;

record ReleaseDetail(
        Release release,
        List<ReleaseVersion> versions
) {}

@RestController
@RequestMapping("/api/vNext")
public class ReleaseVNextController {

    private final ReleaseAppService releaseAppService;

    public ReleaseVNextController(ReleaseAppService releaseAppService) {
        this.releaseAppService = releaseAppService;
    }

    @GetMapping("/namespaces/{namespace}/services/{name}/releases")
    public Result<List<Release>> listReleases(@PathVariable String namespace, @PathVariable String name) {
        return Result.success(releaseAppService.listByService(namespace, name));
    }

    @GetMapping("/releases/{releaseId}")
    public Result<ReleaseDetail> getRelease(@PathVariable String releaseId) {
        Release release = releaseAppService.getRelease(releaseId);
        List<ReleaseVersion> versions = releaseAppService.getVersions(releaseId);
        return Result.success(new ReleaseDetail(release, versions));
    }
}

