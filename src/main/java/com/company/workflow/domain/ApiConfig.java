package com.company.workflow.domain;

import java.util.Map;

public record ApiConfig(
        String method,
        String url,
        Map<String, String> headers,
        Integer connectTimeoutMs,
        Integer readTimeoutMs
) {
}
