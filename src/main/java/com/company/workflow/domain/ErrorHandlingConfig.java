package com.company.workflow.domain;

public record ErrorHandlingConfig(
        String strategy,
        Integer maxRetries,
        Long retryDelayMs,
        boolean continueOnError
) {
}
