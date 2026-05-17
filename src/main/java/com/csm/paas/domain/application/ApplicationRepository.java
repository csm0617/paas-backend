package com.csm.paas.domain.application;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository {
    void save(Application application);
    Optional<Application> findByNameAndNamespace(String name, String namespace);
    List<Application> findByNamespace(String namespace);
    void delete(String name, String namespace);

    void scaleWorkload(String namespace, String appName, String serviceName, String workloadName, int replicas);
    void updateWorkloadImage(String namespace, String appName, String serviceName, String workloadName, String image);
    void restart(String namespace, String name);
    void restartWorkload(String namespace, String appName, String serviceName, String workloadName);
    void rollback(String namespace, String name);
    void rollbackWorkload(String namespace, String appName, String serviceName, String workloadName);
    String getApplicationYaml(String namespace, String name);
    String getWorkloadYaml(String namespace, String name, String serviceName, String workloadName);
    String getApplicationLogs(String namespace, String appName, int tailLines);
}
