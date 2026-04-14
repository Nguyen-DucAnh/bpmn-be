package com.company.workflow.presentation;

import java.util.Map;

public record TriggerWorkflowRequest(
        String businessKey,
        Map<String, Object> context,
        Map<String, Object> trigger
) {
}
