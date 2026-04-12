package com.csm.paas.domain.network;

import java.util.List;

public class K8sIngress {
    private String name;
    private String namespace;
    private List<String> hosts;
    private List<String> paths;
    private List<String> loadBalancerIPs;

    public K8sIngress() {}

    public K8sIngress(String name, String namespace, List<String> hosts, List<String> paths, List<String> loadBalancerIPs) {
        this.name = name;
        this.namespace = namespace;
        this.hosts = hosts;
        this.paths = paths;
        this.loadBalancerIPs = loadBalancerIPs;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public List<String> getHosts() { return hosts; }
    public void setHosts(List<String> hosts) { this.hosts = hosts; }

    public List<String> getPaths() { return paths; }
    public void setPaths(List<String> paths) { this.paths = paths; }

    public List<String> getLoadBalancerIPs() { return loadBalancerIPs; }
    public void setLoadBalancerIPs(List<String> loadBalancerIPs) { this.loadBalancerIPs = loadBalancerIPs; }
}
