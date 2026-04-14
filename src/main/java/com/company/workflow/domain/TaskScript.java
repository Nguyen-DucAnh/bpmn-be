package com.company.workflow.domain;

import java.util.Map;

public record TaskScript(
        String language,
        String entrypoint,
        Map<String, Object> arguments,
        ApiConfig apiConfig,
        OutputConfig outputConfig,
        ErrorHandlingConfig errorHandlingConfig
) {
}
