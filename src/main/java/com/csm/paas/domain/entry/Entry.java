package com.csm.paas.domain.entry;

public record Entry(
        String id,
        String serviceId,
        String namespace,
        String name,
        String host,
        String path,
        int port,
        String protocol,
        boolean tls,
        boolean enabled,
        String createdBy
) {
    public static Entry create(String id, String serviceId, String namespace, String name,
                               String host, String path, int port, String protocol, boolean tls) {
        return new Entry(id, serviceId, namespace, name, host, path, port, protocol, tls, true, null);
    }

    public Entry withEnabled(boolean enabled) {
        return new Entry(id, serviceId, namespace, name, host, path, port, protocol, tls, enabled, createdBy);
    }
}
