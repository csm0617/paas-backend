package com.csm.paas.domain.event;

public class K8sEvent {
    private String namespace;
    private String name;
    private String type;
    private String reason;
    private String message;
    private String involvedObjectKind;
    private String involvedObjectName;
    private String lastTimestamp;

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getInvolvedObjectKind() {
        return involvedObjectKind;
    }

    public void setInvolvedObjectKind(String involvedObjectKind) {
        this.involvedObjectKind = involvedObjectKind;
    }

    public String getInvolvedObjectName() {
        return involvedObjectName;
    }

    public void setInvolvedObjectName(String involvedObjectName) {
        this.involvedObjectName = involvedObjectName;
    }

    public String getLastTimestamp() {
        return lastTimestamp;
    }

    public void setLastTimestamp(String lastTimestamp) {
        this.lastTimestamp = lastTimestamp;
    }
}
