package com.csm.paas.interfaces.rest.vnext.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.List;

public class CreateServiceRequest {
    @NotBlank
    private String name;

    private String description;

    @NotBlank
    @Pattern(regexp = "TCP|UDP|HTTP|GRPC")
    private String protocol;

    @NotEmpty
    @Valid
    private List<PortItem> ports;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public List<PortItem> getPorts() {
        return ports;
    }

    public void setPorts(List<PortItem> ports) {
        this.ports = ports;
    }

    public static class PortItem {
        @NotNull
        @Min(1)
        @Max(65535)
        private Integer port;

        @NotBlank
        @Pattern(regexp = "TCP|UDP")
        private String protocol;

        public Integer getPort() {
            return port;
        }

        public void setPort(Integer port) {
            this.port = port;
        }

        public String getProtocol() {
            return protocol;
        }

        public void setProtocol(String protocol) {
            this.protocol = protocol;
        }
    }
}

