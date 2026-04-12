package com.csm.paas.application.dto;

import java.util.List;

public class CreateIngressCommand {
    private String name;
    private List<IngressRuleDto> rules;

    public CreateIngressCommand() {}

    public CreateIngressCommand(String name, List<IngressRuleDto> rules) {
        this.name = name;
        this.rules = rules;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<IngressRuleDto> getRules() { return rules; }
    public void setRules(List<IngressRuleDto> rules) { this.rules = rules; }

    public static class IngressRuleDto {
        private String host;
        private String path;
        private String pathType; // e.g., Prefix, Exact
        private String serviceName;
        private Integer servicePort;

        public IngressRuleDto() {}

        public IngressRuleDto(String host, String path, String pathType, String serviceName, Integer servicePort) {
            this.host = host;
            this.path = path;
            this.pathType = pathType;
            this.serviceName = serviceName;
            this.servicePort = servicePort;
        }

        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }

        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }

        public String getPathType() { return pathType; }
        public void setPathType(String pathType) { this.pathType = pathType; }

        public String getServiceName() { return serviceName; }
        public void setServiceName(String serviceName) { this.serviceName = serviceName; }

        public Integer getServicePort() { return servicePort; }
        public void setServicePort(Integer servicePort) { this.servicePort = servicePort; }
    }
}
