package com.company.workflow.presentation;

import com.company.workflow.domain.WorkflowInstance;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WorkflowInstanceResponse(
        UUID id,
        UUID workflowDefinitionId,
        String businessKey,
        String status,
        Map<String, Object> context,
        Instant startedAt,
        Instant updatedAt
) {
    public static WorkflowInstanceResponse from(WorkflowInstance workflowInstance) {
        return new WorkflowInstanceResponse(
                workflowInstance.getId(),
                workflowInstance.getWorkflowDefinition() == null ? null : workflowInstance.getWorkflowDefinition().getId(),
                workflowInstance.getBusinessKey(),
                workflowInstance.getStatus(),
                workflowInstance.getContext(),
                workflowInstance.getStartedAt(),
                workflowInstance.getUpdatedAt());
    }
}
