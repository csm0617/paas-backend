package com.csm.paas.interfaces.rest.vnext.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class CreateReleaseRequest {
    @NotBlank
    private String strategy;

    @NotEmpty
    @Valid
    private List<VersionItem> versions;

    public String getStrategy() {
        return strategy;
    }

    public void setStrategy(String strategy) {
        this.strategy = strategy;
    }

    public List<VersionItem> getVersions() {
        return versions;
    }

    public void setVersions(List<VersionItem> versions) {
        this.versions = versions;
    }

    public static class VersionItem {
        @NotBlank
        private String versionName;

        @NotBlank
        private String image;

        @Min(0)
        @Max(1000)
        private Integer replicas;

        private String requestsCpu;
        private String requestsMemory;
        private String limitsCpu;
        private String limitsMemory;

        public String getVersionName() {
            return versionName;
        }

        public void setVersionName(String versionName) {
            this.versionName = versionName;
        }

        public String getImage() {
            return image;
        }

        public void setImage(String image) {
            this.image = image;
        }

        public Integer getReplicas() {
            return replicas;
        }

        public void setReplicas(Integer replicas) {
            this.replicas = replicas;
        }

        public String getRequestsCpu() {
            return requestsCpu;
        }

        public void setRequestsCpu(String requestsCpu) {
            this.requestsCpu = requestsCpu;
        }

        public String getRequestsMemory() {
            return requestsMemory;
        }

        public void setRequestsMemory(String requestsMemory) {
            this.requestsMemory = requestsMemory;
        }

        public String getLimitsCpu() {
            return limitsCpu;
        }

        public void setLimitsCpu(String limitsCpu) {
            this.limitsCpu = limitsCpu;
        }

        public String getLimitsMemory() {
            return limitsMemory;
        }

        public void setLimitsMemory(String limitsMemory) {
            this.limitsMemory = limitsMemory;
        }
    }
}

