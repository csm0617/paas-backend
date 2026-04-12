package com.csm.paas.domain.namespace;

import java.util.Map;

public record ResourceQuotaSpec(Map<String, String> hard) {
}
