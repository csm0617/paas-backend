package com.csm.paas.domain.node;

public class K8sTaint {
    private String key;
    private String value;
    private String effect;

    public K8sTaint() {}

    public K8sTaint(String key, String value, String effect) {
        this.key = key;
        this.value = value;
        this.effect = effect;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getEffect() {
        return effect;
    }

    public void setEffect(String effect) {
        this.effect = effect;
    }
}
