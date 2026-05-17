package com.csm.paas.application.service;

import io.fabric8.kubernetes.api.model.metrics.v1beta1.PodMetrics;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MonitorAppService {

    private final KubernetesClient kubernetesClient;

    public MonitorAppService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public PodMetricsResult getPodMetrics(String namespace, String serviceName) {
        List<PodMetrics> metricsList;
        try {
            if (serviceName != null && !serviceName.isBlank()) {
                Set<String> podNames = kubernetesClient.pods()
                        .inNamespace(namespace)
                        .withLabel("paas.csm.com/service", serviceName)
                        .list()
                        .getItems()
                        .stream()
                        .map(p -> p.getMetadata().getName())
                        .collect(Collectors.toSet());
                metricsList = kubernetesClient.top().pods()
                        .inNamespace(namespace)
                        .metrics()
                        .getItems()
                        .stream()
                        .filter(m -> podNames.contains(m.getMetadata().getName()))
                        .toList();
            } else {
                metricsList = kubernetesClient.top().pods()
                        .inNamespace(namespace)
                        .metrics()
                        .getItems();
            }
        } catch (Exception e) {
            return new PodMetricsResult(List.of(), e.getMessage());
        }

        List<PodMetricItem> items = metricsList.stream().map(m -> {
            String podName = m.getMetadata().getName();
            long cpuNanos = 0;
            long memoryBytes = 0;
            if (m.getContainers() != null) {
                for (var c : m.getContainers()) {
                    if (c.getUsage() != null) {
                        if (c.getUsage().get("cpu") != null) {
                            cpuNanos += parseCpuNanos(c.getUsage().get("cpu").getAmount());
                        }
                        if (c.getUsage().get("memory") != null) {
                            memoryBytes += parseMemoryBytes(c.getUsage().get("memory").getAmount());
                        }
                    }
                }
            }
            double cpuMillis = cpuNanos / 1_000_000.0;
            return new PodMetricItem(podName, cpuMillis, memoryBytes);
        }).toList();

        return new PodMetricsResult(items, null);
    }

    public NamespaceMetricsResult getNamespaceMetrics(String namespace) {
        List<PodMetrics> metricsList;
        try {
            metricsList = kubernetesClient.top().pods()
                    .inNamespace(namespace)
                    .metrics()
                    .getItems();
        } catch (Exception e) {
            return new NamespaceMetricsResult(0, 0, 0, e.getMessage());
        }

        double totalCpu = 0;
        long totalMemory = 0;
        for (var m : metricsList) {
            if (m.getContainers() != null) {
                for (var c : m.getContainers()) {
                    if (c.getUsage() != null) {
                        if (c.getUsage().get("cpu") != null) {
                            totalCpu += parseCpuNanos(c.getUsage().get("cpu").getAmount()) / 1_000_000.0;
                        }
                        if (c.getUsage().get("memory") != null) {
                            totalMemory += parseMemoryBytes(c.getUsage().get("memory").getAmount());
                        }
                    }
                }
            }
        }

        return new NamespaceMetricsResult(metricsList.size(), totalCpu, totalMemory, null);
    }

    private long parseCpuNanos(String value) {
        if (value == null || value.isBlank()) return 0;
        value = value.trim();
        try {
            if (value.endsWith("n")) {
                return Long.parseLong(value.substring(0, value.length() - 1));
            } else if (value.endsWith("u")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 1)) * 1_000);
            } else if (value.endsWith("m")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 1)) * 1_000_000);
            } else {
                return (long) (Double.parseDouble(value) * 1_000_000_000);
            }
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private long parseMemoryBytes(String value) {
        if (value == null || value.isBlank()) return 0;
        value = value.trim();
        try {
            if (value.endsWith("Ki")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 2)) * 1024);
            } else if (value.endsWith("Mi")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 2)) * 1024 * 1024);
            } else if (value.endsWith("Gi")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 2)) * 1024 * 1024 * 1024);
            } else if (value.endsWith("K") || value.endsWith("k")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 1)) * 1000);
            } else if (value.endsWith("M")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 1)) * 1000 * 1000);
            } else if (value.endsWith("G")) {
                return (long) (Double.parseDouble(value.substring(0, value.length() - 1)) * 1000 * 1000 * 1000);
            } else {
                return Long.parseLong(value);
            }
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public record PodMetricItem(String podName, double cpuMillis, long memoryBytes) {}
    public record PodMetricsResult(List<PodMetricItem> items, String error) {}
    public record NamespaceMetricsResult(int podCount, double totalCpuMillis, long totalMemoryBytes, String error) {}
}
