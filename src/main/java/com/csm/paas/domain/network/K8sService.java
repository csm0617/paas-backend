package com.csm.paas.domain.network;

import java.util.List;
import java.util.Map;

public class K8sService {
    private String name;
    private String namespace;
    private String type; // ClusterIP, NodePort, LoadBalancer
    private String clusterIP;
    private List<String> externalIPs;
    private List<ServicePort> ports;
    private Map<String, String> selector;

    public K8sService() {}

    public K8sService(String name, String namespace, String type, String clusterIP, 
                      List<String> externalIPs, List<ServicePort> ports, Map<String, String> selector) {
        this.name = name;
        this.namespace = namespace;
        this.type = type;
        this.clusterIP = clusterIP;
        this.externalIPs = externalIPs;
        this.ports = ports;
        this.selector = selector;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getClusterIP() { return clusterIP; }
    public void setClusterIP(String clusterIP) { this.clusterIP = clusterIP; }

    public List<String> getExternalIPs() { return externalIPs; }
    public void setExternalIPs(List<String> externalIPs) { this.externalIPs = externalIPs; }

    public List<ServicePort> getPorts() { return ports; }
    public void setPorts(List<ServicePort> ports) { this.ports = ports; }

    public Map<String, String> getSelector() { return selector; }
    public void setSelector(Map<String, String> selector) { this.selector = selector; }

    public static class ServicePort {
        private String name;
        private Integer port;
        private Integer targetPort;
        private Integer nodePort;
        private String protocol;

        public ServicePort() {}

        public ServicePort(String name, Integer port, Integer targetPort, Integer nodePort, String protocol) {
            this.name = name;
            this.port = port;
            this.targetPort = targetPort;
            this.nodePort = nodePort;
            this.protocol = protocol;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public Integer getPort() { return port; }
        public void setPort(Integer port) { this.port = port; }

        public Integer getTargetPort() { return targetPort; }
        public void setTargetPort(Integer targetPort) { this.targetPort = targetPort; }

        public Integer getNodePort() { return nodePort; }
        public void setNodePort(Integer nodePort) { this.nodePort = nodePort; }

        public String getProtocol() { return protocol; }
        public void setProtocol(String protocol) { this.protocol = protocol; }
    }
}
