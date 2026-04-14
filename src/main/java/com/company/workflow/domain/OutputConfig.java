package com.company.workflow.domain;

public record OutputConfig(
        String targetPath,
        String format,
        String jsonPath,
        boolean mergeWithContext
) {
}
