with open('/Users/csm/Desktop/Project/test/backend/src/main/java/com/csm/paas/infrastructure/k8s/mapper/DeploymentMapper.java', 'r') as f:
    content = f.read()

new_method = """
    public ContainerSpec toWorkloadContainerSpec(Deployment d) {
        var tpl = d.getSpec().getTemplate();
        var podSpec = tpl.getSpec();
        var k8sContainer = podSpec.getContainers().get(0);

        String workloadName = d.getMetadata().getLabels().get("paas.csm.com/workload");
        int replicas = d.getSpec().getReplicas() != null ? d.getSpec().getReplicas() : 1;

        List<ContainerPort> ports = new java.util.ArrayList<>();
        if (k8sContainer.getPorts() != null) {
            ports = k8sContainer.getPorts().stream()
                    .map(p -> new ContainerPort(p.getContainerPort(), p.getProtocol() != null ? p.getProtocol() : "TCP", null))
                    .collect(Collectors.toList());
        }

        Map<String, String> env = new java.util.HashMap<>();
        if (k8sContainer.getEnv() != null) {
            k8sContainer.getEnv().forEach(e -> env.put(e.getName(), e.getValue()));
        }

        return new ContainerSpec(
                workloadName,
                k8sContainer.getImage(),
                ports,
                env,
                k8sContainer.getLivenessProbe() != null ? new ProbeSpec("/", 80, 0, 10) : null,
                k8sContainer.getReadinessProbe() != null ? new ProbeSpec("/", 80, 0, 10) : null,
                new ResourcesSpec(null, null, null, null),
                List.of(),
                List.of(),
                replicas,
                new ScalingPolicy(replicas, replicas, null, null),
                new NetworkSpec(false, "ClusterIP", false, null),
                new SchedulingSpec(Map.of(), "", "")
        );
    }
"""

insertion_point = content.rfind("}")
content = content[:insertion_point] + new_method + content[insertion_point:]

with open('/Users/csm/Desktop/Project/test/backend/src/main/java/com/csm/paas/infrastructure/k8s/mapper/DeploymentMapper.java', 'w') as f:
    f.write(content)
