package com.csm.paas.application.dto;

import com.csm.paas.domain.network.K8sService.ServicePort;

import java.util.List;
import java.util.Map;

public class CreateServiceCommand {
    private String name;
    private String type;
    private List<ServicePort> ports;
    private Map<String, String> selector;

    public CreateServiceCommand() {}

    public CreateServiceCommand(String name, String type, List<ServicePort> ports, Map<String, String> selector) {
        this.name = name;
        this.type = type;
        this.ports = ports;
        this.selector = selector;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public List<ServicePort> getPorts() { return ports; }
    public void setPorts(List<ServicePort> ports) { this.ports = ports; }

    public Map<String, String> getSelector() { return selector; }
    public void setSelector(Map<String, String> selector) { this.selector = selector; }
}
